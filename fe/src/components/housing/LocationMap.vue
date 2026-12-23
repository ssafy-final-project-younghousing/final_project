<script setup>
import { defineAsyncComponent, computed, reactive, ref, watch, onScopeDispose } from 'vue'
import { request } from '../../api/http.js'
import { query, getHexClusters } from '../../api/housing.js'
import { createLocationMap } from '../../utils/locationMapEngine.js'
import {
  DEFAULT_HEX_CHUNK_SIZE,
  DEFAULT_HEX_CONCURRENCY,
  aggregationVersionFor,
  buildHexGeoJson,
  chunkCells,
  createHexSpatialCache,
  evaluateBudgetState,
  fetchHexChunks,
  formatManwonShort,
  placesToHexItems,
  viewportToHexCells,
  zoomToLod,
} from '../../utils/hexSpatialCache.js'
import LoadingSkeleton from '../common/LoadingSkeleton.vue'
import mapPreview from '../../assets/housing/map-preview.png'

const props = defineProps({
  address: { type: String, default: '' },
  defaultCoordinates: { type: Object, default: null },
  explore: Boolean,
  propertyType: { type: String, default: 'ALL' },
  leaseType: { type: String, default: 'MONTHLY_RENT' },
  budgetOnly: Boolean,
  maxMonthlyBudgetManwon: { type: Number, default: null },
})
const emit = defineEmits(['select-dong', 'select-place', 'select-hex'])

const target = ref(null)
const coordinates = ref(null)
const ready = ref(false)
const mapLoading = ref(false)
const message = ref('주소를 선택하면 위치를 확인할 수 있어요.')
const clusterError = ref('')
const category = defineModel('category', { default: 'APT' })
const origin = ref(null)
const radius = computed(() => (category.value === 'OFFICETEL' ? 2000 : 1000))
const residential = computed(() => ['APT', 'OFFICETEL'].includes(category.value))
const selected = ref('')

// Spatial UX state
const currentZoom = ref(13.8)
const styleMode = ref('liberty')
const hexVisible = ref(false)
let gridCells = []
const diagnostics = import.meta.env.DEV && new URLSearchParams(location.search).has('debugMap')
const MapDiagnostics = import.meta.env.DEV
  ? defineAsyncComponent(() => import('./MapDiagnostics.vue'))
  : null
const selectedHexId = ref(null)
const hexItems = ref([])
const failedHexCells = ref([])
const hexCache = createHexSpatialCache(600)
let hexRequestSeq = 0
const previousResponses = new Map()
const hud = reactive({
  viewportCells: 0,
  clientHits: 0,
  deltaRequested: 0,
  dbQueries: 0,
  estimatedLegacyQueries: 0,
  elapsedMs: 0,
  cacheTier: 'IDLE',
  singleFlightShared: false,
  notModified: false,
  totalViewportCells: 0,
  totalClientHits: 0,
  totalSavedQueries: 0,
})
const lod = computed(() => zoomToLod(currentZoom.value))
const clientHitRate = computed(() =>
  hud.totalViewportCells > 0 ? Math.round((hud.totalClientHits / hud.totalViewportCells) * 100) : 0,
)
function tradeFor(place) {
  return place.trades?.find((t) => t.leaseType === props.leaseType)
}
function price(place) {
  const t = tradeFor(place)
  if (!t) return ''
  const deposit = t.depositManwon.toLocaleString('ko-KR')
  return t.leaseType === 'JEONSE'
    ? '전세 ' + deposit + '만'
    : '보증금 ' + deposit + '만 · 월 ' + t.monthlyRentManwon + '만'
}
function placeBudgetState(place) {
  if (!props.maxMonthlyBudgetManwon || props.leaseType === 'JEONSE') return 'neutral'
  const t = tradeFor(place)
  if (!t || t.monthlyRentManwon == null) return 'neutral'
  return t.monthlyRentManwon <= props.maxMonthlyBudgetManwon ? 'within' : 'over'
}
function pick(place) {
  const center = map?.getCenter?.()
  const camera = center && { lat: center.lat, lng: center.lng, zoom: map.getZoom() }
  focusPlace(place)
  if (!residential.value) return
  selected.value = place.id
  showPlaces()
  emit(
    'select-place',
    {
      ...place,
      propertyType: category.value === 'APT' ? 'APARTMENT' : 'OFFICETEL',
    },
    camera,
  )
}
function zoomToHex(hexItem) {
  if (!ready.value || !map || !hexItem) return
  selectedHexId.value = hexItem.hexId
  map.zoomTo?.(Number(hexItem.centerLat), Number(hexItem.centerLng), 15.2)
  renderHexLayer()
}
function changeStyle(nextMode) {
  styleMode.value = nextMode
  if (ready.value && map) {
    map.setStyle?.(nextMode)
    message.value = map.provider
  }
}

const places = ref([])
const placesBusy = ref(false)
const placesError = ref('')
const highlights = computed(() =>
  residential.value
    ? places.value.toSorted((a, b) => Number(Boolean(tradeFor(b))) - Number(Boolean(tradeFor(a))))
    : [],
)
defineExpose({
  clearSelection(camera) {
    selected.value = ''
    if (camera) map?.zoomTo?.(camera.lat, camera.lng, camera.zoom)
    showPlaces()
  },
  placesBusy,
  placesError,
  loadPlaces,
  highlights,
  pick,
  price,
  tradeFor,
  placeBudgetState,
  zoomToHex,
})

const mapLink = computed(
  () =>
    coordinates.value &&
    `https://www.openstreetmap.org/?mlat=${coordinates.value.latitude}&mlon=${coordinates.value.longitude}#map=17/${coordinates.value.latitude}/${coordinates.value.longitude}`,
)
const residentialCategories = [
  ['APT', '아파트'],
  ['OFFICETEL', '오피스텔'],
]
const CATEGORY_ICON_SVG = {
  APT: '<svg viewBox="0 0 20 20" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><rect x="3.5" y="2.5" width="9" height="15" rx="1.5"/><path d="M12.5 8.5h4v9h-4"/><path d="M6.5 6h3M6.5 9.5h3M6.5 13h3M14.5 11.5h.01M14.5 14.5h.01"/></svg>',
  OFFICETEL:
    '<svg viewBox="0 0 20 20" width="15" height="15" fill="none" stroke="currentColor" stroke-width="1.75" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><path d="M4 17.5V5.5L10 2.5l6 3v12"/><path d="M2.5 17.5h15"/><path d="M8 8.5h4M8 12h4M9.2 17.5v-3h1.6v3"/></svg>',
}
const categories = [
  ['APT', '아파트'],
  ['OFFICETEL', '오피스텔'],
  ['SW8', '지하철'],
  ['CS2', '편의점'],
  ['MT1', '마트'],
  ['HP8', '병원'],
  ['PM9', '약국'],
]

let placesController
let placeMarkers = []
function clearPlaces() {
  placeMarkers.forEach((marker) => marker.remove())
  placeMarkers = []
}
function focusPlace(place) {
  if (ready.value && map) {
    map.focus(place.latitude, place.longitude)
  }
}

// Give the selected building and reported prices priority. The full list stays accessible below.
let frame
function layoutMarkers() {
  cancelAnimationFrame(frame)
  frame = requestAnimationFrame(() => {
    if (!target.value || !residential.value) return
    const nodes = [...target.value.querySelectorAll('.building-marker, .hex-cluster-pill')]
    const rank = (node) =>
      node.getAttribute('aria-pressed') === 'true'
        ? 3
        : node.classList.contains('within-budget')
          ? 2
          : node.querySelector('strong')
            ? 1
            : 0
    nodes.sort((a, b) => rank(b) - rank(a))
    nodes.forEach((node) => node.classList.remove('compact-marker'))
    const bounds = nodes.map((node) => node.getBoundingClientRect())
    const used = []
    bounds.forEach((r, i) => {
      if (
        used.some(
          (b) =>
            r.left < b.right + 4 &&
            r.right + 4 > b.left &&
            r.top < b.bottom + 4 &&
            r.bottom + 4 > b.top,
        )
      ) {
        nodes[i].classList.add('compact-marker')
      } else used.push(r)
    })
  })
}

function showPlaces() {
  clearPlaces()
  if (!ready.value || !map) return
  if (props.explore && map.getZoom && !lod.value.showPlaces && residential.value) {
    showClusterBadges()
    return
  }
  places.value.forEach((place) => {
    if (props.budgetOnly && placeBudgetState(place) === 'over') return
    const button = document.createElement('button')
    button.type = 'button'
    button.className = 'location-map-cluster'
    button.setAttribute('aria-label', place.name + ' ' + price(place))
    button.title = place.name + ' ' + price(place)
    if (residential.value) {
      button.classList.add(
        'building-marker',
        category.value === 'OFFICETEL' ? 'poi-officetel' : 'poi-apt',
      )
      button.setAttribute('aria-pressed', String(selected.value === place.id))
      const budgetState = placeBudgetState(place)
      if (budgetState === 'within') button.classList.add('within-budget')
      if (budgetState === 'over') button.classList.add('over-budget')

      const head = document.createElement('span')
      head.className = 'poi-head'
      const icon = document.createElement('span')
      icon.className = 'poi-icon'
      icon.innerHTML = CATEGORY_ICON_SVG[category.value] || CATEGORY_ICON_SVG.APT
      const title = document.createElement('span')
      title.className = 'poi-name'
      title.textContent = place.name
      button.dataset.short = place.name.replace(/(아파트|오피스텔)$/, '') || place.name
      head.append(icon, title)
      button.append(head)

      if (price(place)) {
        const amount = document.createElement('strong')
        amount.textContent = price(place)
        button.append(amount)
      }
    } else {
      button.textContent = place.name
    }
    button.addEventListener('click', () => pick(place))
    placeMarkers.push(map.addOverlay(place.latitude, place.longitude, button))
  })
  layoutMarkers()
}

function showClusterBadges() {
  if (!ready.value || !map) return
  const clusters = mergedHexItems()
  const typeLabel = category.value === 'OFFICETEL' ? '오피스텔' : '아파트'
  clusters.forEach((item) => {
    const lat = Number(item.centerLat)
    const lng = Number(item.centerLng)
    if (!Number.isFinite(lat) || !Number.isFinite(lng)) return
    const count = item.complexCount || item.txCount || 0
    if (count <= 0) return
    const metric =
      props.leaseType === 'JEONSE'
        ? (item.medianDepositManwon ?? item.jeonseSummary?.medianDepositManwon)
        : (item.medianRentManwon ?? item.wolseSummary?.medianRentManwon)
    const budgetState = evaluateBudgetState(item, props.leaseType, props.maxMonthlyBudgetManwon)

    const button = document.createElement('button')
    button.type = 'button'
    button.className = 'location-map-cluster hex-cluster-pill'
    if (budgetState === 'within') button.classList.add('within-budget')
    if (budgetState === 'over') button.classList.add('over-budget')
    const countText =
      props.maxMonthlyBudgetManwon && props.leaseType !== 'JEONSE' && item.budgetMatched != null && item.pricedCount > 0
        ? `${item.budgetMatched}/${item.pricedCount}단지`
        : item.complexCount
          ? `${typeLabel} ${item.complexCount}곳`
          : `거래 ${item.txCount}건`
    const priceText =
      metric != null
        ? (props.leaseType === 'JEONSE' ? '전세 ' : '월 ') + formatManwonShort(metric)
        : ''
    button.setAttribute('aria-label', `${countText} ${priceText} 확대 보기`.trim())
    const text = document.createElement('span')
    text.textContent = countText
    button.dataset.count = countText.replace(/^(아파트|오피스텔|거래) /, '')
    button.append(text)
    if (priceText) {
      const strong = document.createElement('strong')
      strong.textContent = priceText
      button.append(strong)
    }
    button.addEventListener('click', () => {
      selectedHexId.value = item.hexId
      emit('select-hex', { ...item, budgetState })
      zoomToHex(item)
    })
    placeMarkers.push(map.addOverlay(lat, lng, button))
  })
  layoutMarkers()
}

async function loadPlaces() {
  placesController?.abort()
  clearPlaces()
  places.value = []
  placesError.value = ''
  if (!coordinates.value || !origin.value) {
    placesBusy.value = false
    return
  }
  const abort = new AbortController()
  placesController = abort
  placesBusy.value = true
  showPlaces()
  try {
    const result = await request(
      '/places/nearby' +
        query({
          latitude: origin.value.latitude,
          longitude: origin.value.longitude,
          category: category.value,
          radius: radius.value,
        }),
      { signal: abort.signal },
    )
    if (abort.signal.aborted || disposed) return
    const isComplex = place => !/(?:아파트|단지|\s)\s*\d+동$|(?:정문|후문|관리사무소|상가|주차장|빌라|주택(?:[A-Z]동)?)$/.test(place.name)
    const expand = props.explore && category.value === 'APT'
    places.value = expand ? result.items.filter(isComplex) : result.items
    showPlaces()
    renderHexLayer()
    // A distance-ranked result can exhaust its page on just a few nearby blocks.
    if (!expand || places.value.length >= 20) return
    const center = origin.value
    const east = 111320 * Math.cos(center.latitude * Math.PI / 180)
    const nearby = await Promise.allSettled([-1, 1].map(direction =>
      request('/places/nearby' + query({
        latitude: center.latitude + direction * 0.004,
        longitude: center.longitude,
        category: 'APT',
        radius: radius.value,
      }), { signal: abort.signal }),
    ))
    if (abort.signal.aborted || disposed) return
    const unique = new Map(places.value.map(place => [place.id, place]))
    for (const page of nearby) {
      if (page.status !== 'fulfilled') continue
      for (const place of page.value.items) {
        if (!isComplex(place) || unique.has(place.id)) continue
        const distanceMeters = Math.round(Math.hypot(
          (place.latitude - center.latitude) * 111320,
          (place.longitude - center.longitude) * east,
        ))
        if (distanceMeters <= radius.value) unique.set(place.id, { ...place, distanceMeters })
      }
    }
    places.value = [...unique.values()].sort((a,b) => a.distanceMeters - b.distanceMeters)
    showPlaces()
    renderHexLayer()
  } catch {
    if (!abort.signal.aborted) placesError.value = '주변 시설을 불러오지 못했어요.'
  } finally {
    if (!abort.signal.aborted) placesBusy.value = false
  }
}

watch(category, () => {
  selected.value = ''
  loadPlaces()
})
watch(
  () => [props.leaseType, props.maxMonthlyBudgetManwon, props.budgetOnly],
  () => {
    showPlaces()
    renderHexLayer()
  },
)

function refreshCenter() {
  if (props.explore && selected.value) return
  if (!ready.value || !map || !origin.value || !coordinates.value || !map.bounds) return
  const b = map.bounds()
  const latitude = (b.swLat + b.neLat) / 2
  const longitude = (b.swLng + b.neLng) / 2
  if (Math.hypot(latitude - origin.value.latitude, longitude - origin.value.longitude) < 0.0022)
    return
  if (latitude < 33 || latitude > 39 || longitude < 124 || longitude > 132) return
  origin.value = { latitude, longitude }
  void loadPlaces()
}

let controller
let observer
let map
let idle
let clusterController
let clusterTimer
let disposed = false
let overlays = []
function clearOverlays() {
  overlays.forEach((overlay) => overlay.remove())
  overlays = []
}
function releaseMap() {
  cancelAnimationFrame(frame)
  observer?.disconnect()
  clusterController?.abort()
  clearTimeout(clusterTimer)
  clearOverlays()
  placesController?.abort()
  clearPlaces()
  map?.destroy()
  map = null
}

function mergedHexItems() {
  const byId = new Map()
  for (const item of hexItems.value) {
    if (item.resolution === lod.value.resolution) byId.set(item.hexId, item)
  }
  const fromPlaces = placesToHexItems(
    props.budgetOnly
      ? places.value.filter((place) => placeBudgetState(place) !== 'over')
      : places.value,
    {
      resolution: lod.value.resolution,
      leaseType: props.leaseType,
      maxMonthlyBudgetManwon: props.maxMonthlyBudgetManwon,
    },
  )
  for (const item of fromPlaces) {
    // A transaction count is not a building count. Prefer observed complexes in the same cell.
    const aggregate = byId.get(item.hexId)
    if (!aggregate?.complexCount || aggregate.complexCount < item.complexCount || props.budgetOnly)
      byId.set(item.hexId, item)
  }
  if (props.budgetOnly) {
    for (const [id, item] of byId) {
      if (evaluateBudgetState(item, props.leaseType, props.maxMonthlyBudgetManwon) === 'over')
        byId.delete(id)
    }
  }
  return [...byId.values()]
}

function renderHexLayer() {
  if (!diagnostics || !props.explore || !ready.value || !map?.setHexLayer) return
  const visible = hexVisible.value && lod.value.showHex
  const combined = visible ? mergedHexItems() : []
  const cells = visible ? gridCells.filter((cell) => cell.resolution === lod.value.resolution) : []
  const geojson = buildHexGeoJson(cells, { selectedHexId: selectedHexId.value })
  map.setHexLayer(geojson, {
    visible,
    opacity: 0.22,
    onSelectHex: (hexId) => {
      selectedHexId.value = hexId
      const item = combined.find((row) => row.hexId === hexId)
      if (item) {
        emit('select-hex', {
          ...item,
          budgetState: evaluateBudgetState(item, props.leaseType, props.maxMonthlyBudgetManwon),
        })
        zoomToHex(item)
      }
      renderHexLayer()
    },
  })
}

watch(hexVisible, renderHexLayer)

async function loadHexClusters() {
  if (!props.explore || !map || !ready.value || !map.bounds) return
  clusterController?.abort()
  clusterError.value = ''
  const bounds = map.bounds()
  const activeLod = zoomToLod(map.getZoom ? map.getZoom() : currentZoom.value)
  if (!activeLod.showHex) {
    hexItems.value = []
    renderHexLayer()
    return
  }
  const visibleCells = viewportToHexCells(bounds, activeLod.resolution)
  if (!visibleCells.length) {
    hexItems.value = []
    renderHexLayer()
    showPlaces()
    return
  }
  const aggVersion = aggregationVersionFor(props.propertyType)
  const filterKey = `${activeLod.resolution}:${props.propertyType}:${props.leaseType}:12:${aggVersion}`
  const { cachedItems, cachedCount, missingCells } = hexCache.diff(filterKey, visibleCells)

  if (diagnostics) {
    const delta = new Set(missingCells)
    gridCells = visibleCells.map((hexId) => ({
      hexId,
      resolution: activeLod.resolution,
      cacheStatus: delta.has(hexId) ? 'delta' : 'hit',
    }))
  }

  // Paint cached cells immediately to eliminate flicker during panning/zooming.
  hexItems.value = cachedItems
  failedHexCells.value = []
  renderHexLayer()
  showPlaces()

  hud.viewportCells = visibleCells.length
  hud.clientHits = cachedCount
  hud.deltaRequested = missingCells.length
  hud.totalViewportCells += visibleCells.length
  hud.totalClientHits += cachedCount

  const estFull = visibleCells.length * (props.propertyType === 'ALL' ? 4 : 1) * 12

  if (missingCells.length === 0) {
    hud.dbQueries = 0
    hud.estimatedLegacyQueries = estFull
    hud.elapsedMs = 0
    hud.cacheTier = 'CLIENT_LRU_HIT'
    hud.singleFlightShared = false
    hud.notModified = false
    hud.totalSavedQueries += estFull
    return
  }

  clusterController = new AbortController()
  const signal = clusterController.signal
  const seq = ++hexRequestSeq
  const chunks = chunkCells(missingCells, DEFAULT_HEX_CHUNK_SIZE)
  const outcome = await fetchHexChunks({
    chunks,
    concurrency: DEFAULT_HEX_CONCURRENCY,
    signal,
    fetcher: async (chunk) => {
      const requestKey = `${filterKey}:${chunk.join(',')}`
      const previous = previousResponses.get(requestKey)
      const etag = previous?.etag
      const response = await getHexClusters(
        {
          resolution: activeLod.resolution,
          cells: chunk.join(','),
          propertyType: props.propertyType,
          leaseType: props.leaseType,
          months: 12,
          maxMonthlyBudgetManwon: props.maxMonthlyBudgetManwon ?? undefined,
        },
        { signal, etag },
      )
      return { requestKey, previous, etag, response }
    },
  })

  if (outcome.aborted || seq !== hexRequestSeq || signal.aborted || disposed) return

  let totalDbQueries = 0
  let totalEstimatedLegacy = 0
  let maxElapsedMs = 0
  let anyNotModified = false
  let allNotModified = outcome.succeeded.length > 0
  let lastTier = ''
  let anySingleFlight = false

  for (const { chunk, result } of outcome.succeeded) {
    const { requestKey, previous, etag, response } = result
    if (response.notModified && previous) {
      hexCache.putBatch(filterKey, chunk, previous.items, etag)
      anyNotModified = true
      continue
    }
    allNotModified = false
    const payload = response.data
    if (response.etag) {
      previousResponses.set(requestKey, { etag: response.etag, items: payload.items || [] })
      if (previousResponses.size > 16)
        previousResponses.delete(previousResponses.keys().next().value)
    }
    hexCache.putBatch(filterKey, chunk, payload.items || [], response.etag)
    const diag = payload.diagnostics
    if (diag) {
      totalDbQueries += diag.dbQueries
      totalEstimatedLegacy += diag.estimatedLegacyQueries
      maxElapsedMs = Math.max(maxElapsedMs, diag.elapsedMs)
      lastTier = diag.cacheTier
      anySingleFlight = anySingleFlight || diag.singleFlightShared
    }
  }

  hexItems.value = hexCache.allForFilter(filterKey, visibleCells)
  failedHexCells.value = outcome.failedCells
  renderHexLayer()
  if (!lod.value.showPlaces) showPlaces()

  if (outcome.failedCells.length > 0) {
    clusterError.value = `일부 영역(${outcome.failedCells.length}개 셀)을 불러오지 못했어요.`
  }
  if (allNotModified && anyNotModified) {
    hud.dbQueries = 0
    hud.elapsedMs = 0
    hud.cacheTier = 'HTTP_304_ETAG'
    hud.notModified = true
    hud.totalSavedQueries += estFull
  } else if (lastTier) {
    hud.dbQueries = totalDbQueries
    hud.estimatedLegacyQueries = totalEstimatedLegacy
    hud.elapsedMs = maxElapsedMs
    hud.cacheTier = lastTier
    hud.singleFlightShared = anySingleFlight
    hud.notModified = false
    hud.totalSavedQueries += Math.max(0, totalEstimatedLegacy - totalDbQueries)
  }
}

watch(
  () => [props.propertyType, props.leaseType],
  () => {
    void loadHexClusters()
  },
)

watch(
  () => [props.address, props.defaultCoordinates],
  ([address, fallbackCoords], _previous, onCleanup) => {
    const activeTarget = address || (props.explore ? fallbackCoords?.addressText : '')
    const useFallbackDirectly = !address && Boolean(props.explore && fallbackCoords)
    controller?.abort()
    if (!activeTarget || !ready.value) releaseMap()
    else {
      clearTimeout(clusterTimer)
      clusterController?.abort()
      placesController?.abort()
      clearOverlays()
      clearPlaces()
    }
    const abort = new AbortController()
    controller = abort
    ready.value = Boolean(map)
    mapLoading.value = Boolean(activeTarget)
    coordinates.value = null
    places.value = []
    placesError.value = ''
    placesBusy.value = false
    selected.value = ''
    message.value = activeTarget
      ? '위치를 확인하고 있어요.'
      : '주소를 선택하면 위치를 확인할 수 있어요.'
    if (!activeTarget) return

    const timer = setTimeout(
      async () => {
        try {
          const result = useFallbackDirectly
            ? fallbackCoords
            : await request('/addresses/coordinates' + query({ query: address }), {
                signal: abort.signal,
              })
          if (abort.signal.aborted || disposed) return
          origin.value = coordinates.value = result
          void loadPlaces()
          if (map) {
            map.recenter(result.latitude, result.longitude)
            if (address) map.zoomTo?.(result.latitude, result.longitude, 15.1)
            message.value = map.provider + ' · 주소 검색 결과 위치'
            void loadHexClusters()
            return
          }
          const engine = await createLocationMap(
            target.value,
            result,
            props.explore,
            abort.signal,
            {
              styleMode: styleMode.value,
            },
          )
          if (abort.signal.aborted || disposed || !target.value) {
            engine?.destroy()
            return
          }
          map = engine
          if (map.getZoom) {
            currentZoom.value = map.getZoom()
          }
          map.onZoom?.(() => {
            if (!map?.getZoom) return
            currentZoom.value = map.getZoom()
          })
          observer = new ResizeObserver(() => {
            map?.resize()
            layoutMarkers()
          })
          observer.observe(target.value)
          ready.value = true
          message.value =
            map.provider + (useFallbackDirectly ? ' · 기본 탐색 지역' : ' · 주소 검색 결과 위치')
          showPlaces()
          idle = () => {
            if (map?.getZoom) currentZoom.value = map.getZoom()
            showPlaces()
            renderHexLayer()
            clearTimeout(clusterTimer)
            clusterTimer = setTimeout(() => {
              refreshCenter()
              void loadHexClusters()
            }, 160)
          }
          if (props.explore) {
            map.onIdle?.(idle)
            void loadHexClusters()
          }
        } catch {
          if (!abort.signal.aborted && map && !coordinates.value) {
            releaseMap()
            ready.value = false
          }
          if (!abort.signal.aborted)
            message.value = coordinates.value
              ? '확인된 위치는 지도 링크에서 열 수 있어요.'
              : '위치를 확인하지 못했어요. 주소를 다시 확인해 주세요.'
        } finally {
          if (!abort.signal.aborted) mapLoading.value = false
        }
      },
      useFallbackDirectly ? 0 : 350,
    )
    onCleanup(() => {
      clearTimeout(timer)
      abort.abort()
    })
  },
  { immediate: true },
)

onScopeDispose(() => {
  disposed = true
  controller?.abort()
  releaseMap()
})
</script>
<template>
  <div v-if="explore" class="place-categories" aria-label="지도에 표시할 주택 유형">
    <button
      v-for="[code, label] in residentialCategories"
      :key="code"
      type="button"
      class="category-pill"
      :aria-pressed="category === code"
      @click="category = code"
    >
      <span class="cat-icon" v-html="CATEGORY_ICON_SVG[code]" />
      <span>{{ label }}</span>
    </button>
  </div>
  <figure class="location-map" :class="{ explore, 'map-ready': ready, reserving: mapLoading }">
    <div class="map-viewport">
      <div v-if="mapLoading && !ready" class="map-skeleton">
        <LoadingSkeleton layout="map" label="지도와 주소 위치를 불러오고 있어요." />
      </div>
      <MapDiagnostics
        v-if="diagnostics && explore && ready"
        v-model:hex-visible="hexVisible"
        :current-zoom="currentZoom"
        :lod="lod"
        :hud="hud"
        :client-hit-rate="clientHitRate"
        :style-mode="styleMode"
        @change-style="changeStyle"
      />
      <small v-if="clusterError && lod.showHex && !places.length" role="status">{{
        clusterError
      }}</small>
      <div ref="target" class="location-map-canvas" aria-label="선택한 주소의 실제 위치" />
      <div v-if="!mapLoading && !ready && coordinates" class="map-location">
        <strong>{{ coordinates.addressText }}</strong>
        <a class="button button-primary" :href="mapLink" target="_blank" rel="noopener noreferrer"
          >OpenStreetMap에서 위치 보기 ↗</a
        >
      </div>
      <img
        v-else-if="!mapLoading && !ready"
        :src="mapPreview"
        alt="지도 미리보기 예시"
        loading="lazy"
      />
    </div>
    <figcaption v-if="!explore || (!ready && !mapLoading)">
      <span>{{ ready || coordinates ? message : '예시 지도 · ' + message }}</span><a
        v-if="coordinates && ready"
        :href="mapLink"
        target="_blank"
        rel="noopener noreferrer"
        >지도에서 위치 확인 ↗</a
      >
      <span v-if="coordinates?.precision === 'DONG_CENTER'"
        >동 중심 기준이에요. 집의 정확한 위치는 지번·도로명 주소를 선택해 주세요.</span
      >
    </figcaption>
  </figure>
  <section v-if="coordinates && !explore" class="nearby-places" aria-label="주변 주택·생활 시설">
    <header>
      <h3>주변 주택·생활 시설</h3>
      <span>중심 반경 {{ radius / 1000 }}km · 직선 거리</span>
    </header>
    <div v-if="!explore" class="place-categories" aria-label="시설 종류">
      <button
        v-for="[code, label] in categories"
        :key="code"
        type="button"
        :aria-pressed="category === code"
        @click="category = code"
      >
        {{ label }}
      </button>
    </div>
    <LoadingSkeleton
      v-if="placesBusy"
      layout="places"
      :count="5"
      label="주변 시설을 확인하고 있어요."
    />
    <div v-else-if="placesError" role="alert">
      {{ placesError }} <button type="button" @click="loadPlaces">다시 시도</button>
    </div>
    <p v-else-if="!places.length">반경 {{ radius / 1000 }}km 안에 검색된 시설이 없어요.</p>
    <ul v-else>
      <li v-for="place in places" :key="place.id">
        <button type="button" :disabled="!ready && !residential" @click="pick(place)">
          <strong>{{ place.name }} {{ price(place) }}</strong
          ><span>{{ place.address }}</span>
        </button>
        <span>{{ place.distanceMeters.toLocaleString() }}m</span>
        <a
          :href="place.sourceUrl"
          target="_blank"
          rel="noopener noreferrer"
          :aria-label="place.name + ' 상세 보기'"
          >상세 ↗</a
        >
      </li>
    </ul>
    <p class="place-note">
      조회한 {{ places.length }}곳을 거리순으로 표시해요. 실제 도보 경로·운영 여부는 상세에서
      확인하세요.
    </p>
  </section>
</template>
<style scoped>
.map-skeleton {
  position: absolute;
  inset: 0;
  z-index: 2;
}
.map-skeleton :deep(.skeleton-layout > div),
.map-skeleton :deep(.skeleton-layout),
.map-skeleton :deep(.skeleton-map) {
  height: 100% !important;
  border-radius: inherit;
}
.map-location {
  display: grid;
  justify-items: center;
  gap: 16px;
  padding: 40px 16px;
  text-align: center;
}
.location-map {
  position: relative;
  margin: 0;
  border-radius: 16px;
  overflow: hidden;
  background: var(--primary-soft);
  z-index: 0;
}
.map-viewport {
  position: relative;
}
.location-map-canvas {
  width: 100%;
  height: 340px;
  position: absolute;
  visibility: hidden;
}
.reserving .location-map-canvas {
  position: relative;
}
.map-ready .location-map-canvas {
  position: relative;
  visibility: visible;
}
.map-viewport > img {
  display: block;
  width: 100%;
  height: 340px;
  object-fit: cover;
  opacity: 0.65;
}
.location-map figcaption {
  display: grid;
  gap: 6px;
  padding: 10px 12px;
  font-size: 12px;
  background: white;
  color: var(--muted);
}
.location-map.explore :is(.location-map-canvas, img) {
  height: clamp(460px, 60vh, 660px);
}
.location-map.explore figcaption {
  font-size: 13px;
}
.location-map :deep(.location-map-cluster) {
  border: 1px solid #3157e8;
  border-radius: 999px;
  padding: 10px 14px;
  min-height: 44px;
  color: #fff;
  background: #3157e8;
  font-weight: 700;
  cursor: pointer;
  box-shadow: 0 3px 10px #191f2820;
}
.location-map :deep(.building-marker) {
  display: grid;
  gap: 3px;
  white-space: nowrap;
  border-radius: 12px;
  color: var(--text);
  background: rgba(255, 255, 255, 0.96);
  border: 1px solid #d7dfec;
  padding: 7px 10px;
  font-size: 13px;
  line-height: 1.3;
  box-shadow: 0 4px 12px rgba(15, 23, 42, 0.12);
}
.location-map :deep(.poi-head) {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}
.location-map :deep(.poi-icon) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  border-radius: 6px;
  background: #eff6ff;
  color: #2563eb;
  flex-shrink: 0;
}
.location-map :deep(.poi-officetel .poi-icon) {
  background: #f0fdfa;
  color: #0f766e;
}
.location-map :deep(.poi-name) {
  font-weight: 650;
}
.location-map :deep(.building-marker strong) {
  color: var(--primary-text);
  font-size: 14px;
  padding-left: 25px;
}
.location-map :deep(.hex-cluster-pill) {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  min-height: 34px;
  padding: 5px 11px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.96);
  border: 1px solid #bfdbfe;
  color: #111827;
  font-size: 12px;
  font-weight: 700;
  box-shadow: 0 3px 10px rgba(15, 23, 42, 0.12);
}
.location-map :deep(.hex-cluster-pill strong) {
  color: #2563eb;
  font-size: 12px;
}
.location-map :deep(.hex-cluster-pill.within-budget) {
  background: #ffffff;
  border-color: #2563eb;
  box-shadow:
    0 0 0 2px rgba(37, 99, 235, 0.18),
    0 4px 12px rgba(37, 99, 235, 0.16);
}
.location-map :deep(.hex-cluster-pill.over-budget) {
  background: rgba(255, 255, 255, 0.88);
  border-color: #cbd5e1;
  color: #64748b;
  opacity: 0.78;
}
.location-map :deep(.hex-cluster-pill.over-budget strong) {
  color: #64748b;
}
.category-pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.cat-icon {
  display: inline-flex;
  align-items: center;
}
.location-map :deep(.building-marker.within-budget) {
  border-color: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.25);
}
.location-map :deep(.building-marker.over-budget) {
  opacity: 0.45;
  filter: grayscale(0.6);
}
.location-map :deep(.building-marker:is(:hover, [aria-pressed='true'])) {
  opacity: 1;
  filter: none;
  color: white;
  background: var(--primary);
  border-color: var(--primary);
}
.location-map :deep(.building-marker:is(:hover, [aria-pressed='true']) strong) {
  color: white;
}
.location-map :deep(.location-poi-icon:has(:hover, [aria-pressed='true'])) {
  z-index: 3;
}
.location-map :deep(.location-poi-icon) {
  width: max-content !important;
  border: 0;
  background: transparent;
}
.location-map :deep(.leaflet-marker-icon.location-poi-icon button) {
  transform: translate(-50%, -100%);
}
.location-map :deep(.location-poi-icon button) {
  white-space: nowrap;
  padding: 6px 9px;
  font-size: 12px;
  min-height: 32px;
}
.location-map :deep(.leaflet-control-attribution a) {
  color: #1d4ca1;
}
.location-map :deep(.location-poi-icon:has(.building-marker:not(.compact-marker))) {
  z-index: 2;
}
.location-map
  :deep(
    .location-poi-icon:has(.building-marker:is(:hover, :focus-visible, [aria-pressed='true']))
  ) {
  z-index: 4;
}
.nearby-places {
  margin-top: 20px;
  min-width: 0;
}
.nearby-places header {
  display: flex;
  align-items: baseline;
  flex-wrap: wrap;
  gap: 8px 16px;
}
.nearby-places h3 {
  margin: 0;
  font-size: 18px;
}
.nearby-places header span,
.place-note {
  color: var(--muted);
  font-size: 12px;
}
.place-categories {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 14px 0;
}
.place-categories button {
  border: 1px solid var(--border, #dce2eb);
  border-radius: 999px;
  background: white;
  color: var(--muted);
  padding: 8px 14px;
  min-height: 44px;
  cursor: pointer;
}
.place-categories button[aria-pressed='true'] {
  background: var(--primary-soft);
  color: var(--primary);
  border-color: var(--primary);
}
.nearby-places ul {
  list-style: none;
  margin: 0;
  padding: 0;
  max-height: 300px;
  overflow: auto;
}
.nearby-places li {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 12px 0;
  border-bottom: 1px solid var(--border, #e5e8eb);
}
.nearby-places li > button {
  flex: 1;
  min-width: 0;
  text-align: left;
  border: 0;
  background: transparent;
  padding: 0;
  color: inherit;
  display: grid;
  gap: 4px;
  cursor: pointer;
}
.nearby-places li > button:disabled {
  opacity: 1;
  cursor: default;
}
.nearby-places li > button span {
  color: var(--muted);
  font-size: 12px;
  overflow-wrap: anywhere;
}
.nearby-places li > span,
.nearby-places li > a {
  flex-shrink: 0;
  font-size: 13px;
}
@media (max-width: 720px) {
  .location-map-canvas,
  .map-viewport > img {
    height: 260px;
  }
  .location-map.explore :is(.location-map-canvas, img) {
    height: clamp(360px, 52dvh, 460px);
  }
  .place-categories {
    flex-wrap: nowrap;
    overflow: auto;
  }
  .place-categories button {
    flex: none;
  }
}
.location-map :deep(.hex-cluster-pill.compact-marker:not(:hover, :focus-visible)),
.location-map :deep(.building-marker.compact-marker:not(:hover, :focus-visible)) {
  width: auto;
  height: auto;
  min-height: 28px;
  padding: 4px 8px;
  border: 2px solid white;
  background: var(--primary);
  color: white;
  font-size: 12px;
  border-radius: 16px;
  white-space: nowrap;
}
.location-map :deep(.compact-marker:not(:hover, :focus-visible) > *) { display: none; }
.location-map :deep(.hex-cluster-pill.compact-marker:not(:hover, :focus-visible)::before) {
  content: attr(data-count);
}
.location-map :deep(.building-marker.compact-marker:not(:hover, :focus-visible)::before) {
  content: attr(data-short);
}
</style>
