<script setup>
import { computed, reactive, ref, watch, onScopeDispose } from 'vue'
import { request } from '../../api/http.js'
import { query, getHexClusters } from '../../api/housing.js'
import { createLocationMap } from '../../utils/locationMapEngine.js'
import {
  buildHexGeoJson,
  createHexSpatialCache,
  evaluateBudgetState,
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
  maxMonthlyBudgetManwon: { type: Number, default: null },
})
const emit = defineEmits(['select-dong', 'select-place', 'select-hex'])

const target = ref(null)
const coordinates = ref(null)
const ready = ref(false)
const mapLoading = ref(false)
const message = ref('주소를 선택하면 위치를 확인할 수 있어요.')
const clusterMessage = ref('')
const category = defineModel('category', { default: 'APT' })
const origin = ref(null)
const radius = computed(() => (category.value === 'OFFICETEL' ? 2000 : 1000))
const residential = computed(() => ['APT', 'OFFICETEL'].includes(category.value))
const selected = ref('')

// Spatial UX state
const currentZoom = ref(13.8)
const styleMode = ref('liberty')
const hexVisible = ref(true)
const hudVisible = ref(false)
const selectedHexId = ref(null)
const hexItems = ref([])
const hexCache = createHexSpatialCache(300)
const etagByRequest = new Map()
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
  hud.totalViewportCells > 0
    ? Math.round((hud.totalClientHits / hud.totalViewportCells) * 100)
    : 0,
)
const styleOptions = [
  ['liberty', '벡터'],
  ['osm-detail', 'OSM 상세'],
  ['positron', '심플'],
]

function tradeFor(place) {
  return place.trades?.find((t) => t.leaseType === props.leaseType)
}
function price(place) {
  const t = tradeFor(place)
  if (!t) return ''
  const deposit = t.depositManwon.toLocaleString('ko-KR')
  return t.leaseType === 'JEONSE'
    ? '전세 ' + deposit + '만'
    : '월세 ' + deposit + ' / ' + t.monthlyRentManwon + '만'
}
function placeBudgetState(place) {
  if (!props.maxMonthlyBudgetManwon || props.leaseType === 'JEONSE') return 'neutral'
  const t = tradeFor(place)
  if (!t || t.monthlyRentManwon == null) return 'neutral'
  return t.monthlyRentManwon <= props.maxMonthlyBudgetManwon ? 'within' : 'over'
}
function pick(place) {
  focusPlace(place)
  if (!residential.value) return
  selected.value = place.id
  showPlaces()
  emit('select-place', {
    ...place,
    propertyType: category.value === 'APT' ? 'APARTMENT' : 'OFFICETEL',
  })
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
defineExpose({ highlights, pick, price, tradeFor, placeBudgetState, zoomToHex })

const placeSource = ref('')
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
  CLUSTER:
    '<svg viewBox="0 0 20 20" width="14" height="14" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" aria-hidden="true"><polygon points="10,2 17,6 17,14 10,18 3,14 3,6"/></svg>',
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
    const nodes = [...target.value.querySelectorAll('.building-marker')]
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
    const button = document.createElement('button')
    button.type = 'button'
    button.className = 'location-map-cluster'
    button.setAttribute('aria-label', place.name + ' ' + price(place))
    button.title = place.name + ' ' + price(place)
    if (residential.value) {
      button.classList.add('building-marker', category.value === 'OFFICETEL' ? 'poi-officetel' : 'poi-apt')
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
        ? item.medianDepositManwon ?? item.jeonseSummary?.medianDepositManwon
        : item.medianRentManwon ?? item.wolseSummary?.medianRentManwon
    const budgetState = evaluateBudgetState(item, props.leaseType, props.maxMonthlyBudgetManwon)

    const button = document.createElement('button')
    button.type = 'button'
    button.className = 'location-map-cluster hex-cluster-pill'
    if (budgetState === 'within') button.classList.add('within-budget')
    if (budgetState === 'over') button.classList.add('over-budget')
    const countText =
      item.budgetMatched != null && item.pricedCount > 0
        ? `${item.budgetMatched}/${item.pricedCount}단지`
        : item.complexCount
          ? `${typeLabel} ${item.complexCount}곳`
          : `${item.txCount}건`
    const priceText =
      metric != null
        ? (props.leaseType === 'JEONSE' ? '전세 ' : '월 ') + formatManwonShort(metric)
        : ''
    button.setAttribute('aria-label', `${countText} ${priceText} 확대 보기`.trim())
    const icon = document.createElement('span')
    icon.className = 'poi-icon'
    icon.innerHTML = CATEGORY_ICON_SVG.CLUSTER
    const text = document.createElement('span')
    text.textContent = countText
    button.append(icon, text)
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
}

async function loadPlaces() {
  placesController?.abort()
  clearPlaces()
  placeSource.value = ''
  places.value = []
  placesError.value = ''
  if (!coordinates.value || !origin.value) return
  const abort = new AbortController()
  placesController = abort
  placesBusy.value = true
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
    placeSource.value = result.source === 'OPENSTREETMAP' ? 'OpenStreetMap' : '카카오 Local'
    places.value = result.items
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
watch(() => [props.leaseType, props.maxMonthlyBudgetManwon], () => {
  showPlaces()
  renderHexLayer()
})

function refreshCenter() {
  if (!ready.value || !map || !origin.value || !coordinates.value || !map.bounds) return
  if (props.explore && map.getZoom && !lod.value.showPlaces) return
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
    byId.set(item.hexId, item)
  }
  const fromPlaces = placesToHexItems(places.value, {
    resolution: lod.value.resolution,
    leaseType: props.leaseType,
    maxMonthlyBudgetManwon: props.maxMonthlyBudgetManwon,
  })
  for (const item of fromPlaces) {
    if (!byId.has(item.hexId)) byId.set(item.hexId, item)
  }
  return [...byId.values()]
}

function renderHexLayer() {
  if (!props.explore || !ready.value || !map?.setHexLayer) return
  const combined = mergedHexItems()
  const geojson = buildHexGeoJson(combined, {
    leaseType: props.leaseType,
    maxMonthlyBudgetManwon: props.maxMonthlyBudgetManwon,
    selectedHexId: selectedHexId.value,
  })
  map.setHexLayer(geojson, {
    visible: hexVisible.value && lod.value.showHex,
    opacity: lod.value.hexOpacity,
    onSelectHex: (hexId) => {
      selectedHexId.value = hexId
      const item = combined.find((row) => row.hexId === hexId)
      if (item) {
        emit('select-hex', {
          ...item,
          budgetState: evaluateBudgetState(item, props.leaseType, props.maxMonthlyBudgetManwon),
        })
      }
      renderHexLayer()
    },
  })
}

watch(hexVisible, () => {
  renderHexLayer()
  if (hexVisible.value) void loadHexClusters()
})

async function loadHexClusters() {
  if (!props.explore || !map || !ready.value || !map.bounds || !hexVisible.value) return
  const bounds = map.bounds()
  const activeLod = zoomToLod(map.getZoom ? map.getZoom() : currentZoom.value)
  const visibleCells = viewportToHexCells(bounds, activeLod.resolution)
  if (!visibleCells.length) return
  const filterKey = `${activeLod.resolution}:${props.propertyType}:${props.leaseType}:12`
  const { cachedItems, cachedCount, missingCells } = hexCache.diff(filterKey, visibleCells)

  // Paint cached cells immediately to eliminate flicker during panning/zooming.
  hexItems.value = cachedItems
  renderHexLayer()

  hud.viewportCells = visibleCells.length
  hud.clientHits = cachedCount
  hud.deltaRequested = missingCells.length
  hud.totalViewportCells += visibleCells.length
  hud.totalClientHits += cachedCount

  const estFull =
    visibleCells.length * (props.propertyType === 'ALL' ? 4 : 1) * 12

  if (missingCells.length === 0) {
    hud.dbQueries = 0
    hud.estimatedLegacyQueries = estFull
    hud.elapsedMs = 0
    hud.cacheTier = 'CLIENT_LRU_HIT'
    hud.singleFlightShared = false
    hud.notModified = false
    hud.totalSavedQueries += estFull
    clusterMessage.value =
      '로컬 캐시 히트 · H3 Res ' + activeLod.resolution + ' 생활권 ' + cachedItems.length + '곳'
    return
  }

  clusterController?.abort()
  clusterController = new AbortController()
  const signal = clusterController.signal
  const requestKey = `${filterKey}:${missingCells.join(',')}`
  const etag = etagByRequest.get(requestKey) || null
  clusterMessage.value = '새 영역 ' + missingCells.length + '셀 시세를 조회하고 있어요.'
  try {
    const response = await getHexClusters(
      {
        resolution: activeLod.resolution,
        cells: missingCells.join(','),
        propertyType: props.propertyType,
        leaseType: props.leaseType,
        months: 12,
        maxMonthlyBudgetManwon: props.maxMonthlyBudgetManwon ?? undefined,
      },
      { signal, etag },
    )
    if (signal.aborted || disposed) return
    if (response.notModified) {
      hud.dbQueries = 0
      hud.elapsedMs = 0
      hud.cacheTier = 'HTTP_304_ETAG'
      hud.notModified = true
      hud.totalSavedQueries += estFull
      clusterMessage.value = '데이터 변경 없음(304) · 전송량 0 bytes'
      return
    }
    const payload = response.data
    if (response.etag) etagByRequest.set(requestKey, response.etag)
    hexCache.putBatch(filterKey, missingCells, payload.items || [], response.etag)
    hexItems.value = hexCache.allForFilter(filterKey, visibleCells)
    renderHexLayer()
    if (!lod.value.showPlaces) showPlaces()
    const diag = payload.diagnostics
    if (diag) {
      hud.dbQueries = diag.dbQueries
      hud.estimatedLegacyQueries = diag.estimatedLegacyQueries
      hud.elapsedMs = diag.elapsedMs
      hud.cacheTier = diag.cacheTier
      hud.singleFlightShared = diag.singleFlightShared
      hud.notModified = false
      hud.totalSavedQueries += Math.max(0, diag.estimatedLegacyQueries - diag.dbQueries)
    }
    const count = hexItems.value.length
    clusterMessage.value = count
      ? 'H3 Res ' + activeLod.resolution + ' 공공 실거래 기반 생활권 ' + count + '곳 · 매물 수 아님'
      : '이 영역은 아직 수집된 실거래가 없어요.'
  } catch {
    if (!signal.aborted) {
      clusterMessage.value = '생활권 시세를 불러오지 못했어요.'
    }
  }
}

watch(() => [props.propertyType, props.leaseType], () => {
  void loadHexClusters()
})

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
    placeSource.value = ''
    places.value = []
    placesError.value = ''
    placesBusy.value = false
    selected.value = ''
    clusterMessage.value = ''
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
          const engine = await createLocationMap(target.value, result, props.explore, abort.signal, {
            styleMode: styleMode.value,
          })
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
          message.value = map.provider + (useFallbackDirectly ? ' · 기본 탐색 지역' : ' · 주소 검색 결과 위치')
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
      <div v-if="explore && ready" class="map-hud-top-left" aria-live="polite">
        <span class="lod-badge">Lv.{{ currentZoom.toFixed(1) }} · {{ lod.label }}</span>
        <span class="lod-sub" v-if="hexVisible">H3 Res {{ lod.resolution }}</span>
      </div>
      <div v-if="explore && ready" class="map-controls-bar" role="toolbar" aria-label="지도 상세 제어">
        <div class="style-switcher" role="group" aria-label="지도 스타일">
          <button
            v-for="[id, label] in styleOptions"
            :key="id"
            type="button"
            :aria-pressed="styleMode === id"
            @click="changeStyle(id)"
          >
            {{ label }}
          </button>
        </div>
        <button type="button" :aria-pressed="hexVisible" @click="hexVisible = !hexVisible">
          육각 시세
        </button>
        <button type="button" :aria-pressed="hudVisible" @click="hudVisible = !hudVisible">
          캐시 HUD
        </button>
      </div>
      <aside
        v-if="explore && ready && hudVisible"
        class="spatial-cache-hud"
        aria-label="실시간 공간 캐시 진단 HUD"
      >
        <strong>실시간 공간 캐시 HUD</strong>
        <div class="hud-line">
          <span>뷰포트 <b>{{ hud.viewportCells }}</b>셀</span>
          <span>클라 히트 <b>{{ hud.clientHits }}</b></span>
          <span>Delta <b>{{ hud.deltaRequested }}</b></span>
        </div>
        <div class="hud-line">
          <span>응답 <b>{{ hud.elapsedMs }}ms</b></span>
          <span class="hud-tier">{{ hud.cacheTier }}</span>
          <span>DB <b>{{ hud.dbQueries }}</b>회</span>
        </div>
        <div class="hud-meta">
          기존 추정 {{ hud.estimatedLegacyQueries }}회 · 누적 절감
          <b>{{ hud.totalSavedQueries.toLocaleString('ko-KR') }}</b>회 · 히트율
          <b>{{ clientHitRate }}%</b>
          <span v-if="hud.singleFlightShared"> · Single-Flight 공유</span>
        </div>
      </aside>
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
    <figcaption>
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
      <span v-if="explore"
        >마우스 휠·핀치로 확대/축소할 수 있어요. · 공공 실거래가 기반 생활권 집계 ({{
          formatManwonShort(maxMonthlyBudgetManwon) === '-'
            ? '예산 전체'
            : '월 ' + formatManwonShort(maxMonthlyBudgetManwon) + ' 이하 강조'
        }})</span
      >
      <span v-if="residential && explore"
        >국토교통부 · 이번 달 동일 지번의 최근 신고가(만원) · 월세는 보증금 / 월 임대료</span
      >
      <span v-if="clusterMessage" role="status">{{ clusterMessage }}</span>
    </figcaption>
  </figure>
  <section v-if="coordinates" class="nearby-places" aria-label="주변 주택·생활 시설">
    <header>
      <h3>주변 주택·생활 시설</h3>
      <span
        >중심 반경 {{ radius / 1000 }}km · 직선 거리
        {{ placeSource ? '· ' + placeSource : '' }}</span
      >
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
.map-skeleton :deep(.skeleton-layout),
.map-skeleton :deep(.skeleton-map) {
  height: 100%;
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
.map-hud-top-left {
  position: absolute;
  top: 12px;
  left: 12px;
  z-index: 6;
  display: flex;
  gap: 6px;
  align-items: center;
  pointer-events: none;
}
.lod-badge,
.lod-sub {
  background: rgba(15, 23, 42, 0.86);
  color: #fff;
  border-radius: 999px;
  padding: 5px 11px;
  font-size: 12px;
  font-weight: 700;
  font-variant-numeric: tabular-nums;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.2);
}
.lod-sub {
  background: rgba(37, 99, 235, 0.92);
}
.map-controls-bar {
  position: absolute;
  top: 12px;
  right: 52px;
  z-index: 6;
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  justify-content: flex-end;
  max-width: calc(100% - 210px);
}
.style-switcher {
  display: inline-flex;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid #d0d7e2;
  border-radius: 999px;
  padding: 2px;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.12);
}
.style-switcher button,
.map-controls-bar > button {
  border: 1px solid transparent;
  background: rgba(255, 255, 255, 0.94);
  color: #1f2937;
  font-size: 12px;
  font-weight: 650;
  padding: 5px 10px;
  border-radius: 999px;
  cursor: pointer;
  white-space: nowrap;
}
.map-controls-bar > button {
  border-color: #d0d7e2;
  box-shadow: 0 2px 8px rgba(15, 23, 42, 0.12);
}
.style-switcher button[aria-pressed='true'],
.map-controls-bar > button[aria-pressed='true'] {
  background: #2563eb;
  color: #fff;
  border-color: #2563eb;
}
.spatial-cache-hud {
  position: absolute;
  left: 10px;
  bottom: 36px;
  z-index: 6;
  background: rgba(15, 23, 42, 0.92);
  color: #f8fafc;
  border-radius: 12px;
  padding: 10px 12px;
  font-size: 12px;
  line-height: 1.45;
  font-variant-numeric: tabular-nums;
  max-width: min(350px, calc(100% - 20px));
  box-shadow: 0 8px 24px rgba(15, 23, 42, 0.28);
  display: grid;
  gap: 4px;
}
.spatial-cache-hud strong {
  color: #93c5fd;
  font-size: 12px;
}
.hud-line {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
.hud-tier {
  background: rgba(37, 99, 235, 0.35);
  color: #bfdbfe;
  padding: 0 6px;
  border-radius: 6px;
  font-weight: 700;
}
.hud-meta {
  color: #cbd5e1;
  font-size: 11px;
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
.location-map :deep(.hex-cluster-pill .poi-icon) {
  width: 18px;
  height: 18px;
  background: #eff6ff;
  color: #2563eb;
}
.location-map :deep(.hex-cluster-pill strong) {
  color: #2563eb;
  font-size: 12px;
}
.location-map :deep(.hex-cluster-pill.within-budget) {
  background: #ffffff;
  border-color: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.18), 0 4px 12px rgba(37, 99, 235, 0.16);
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
.location-map :deep(.building-marker.compact-marker:not(:hover, :focus-visible)) {
  width: 16px;
  min-height: 16px;
  height: 16px;
  padding: 0;
  border: 2px solid white;
  background: var(--primary);
  border-radius: 50%;
  overflow: hidden;
  color: transparent;
  font-size: 0;
}
.location-map :deep(.compact-marker:not(:hover, :focus-visible) strong) {
  display: none;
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
  .map-controls-bar {
    top: 46px;
    left: 12px;
    right: 52px;
    max-width: none;
    justify-content: flex-start;
  }
  .spatial-cache-hud {
    bottom: 36px;
    font-size: 11px;
  }
  .place-categories {
    flex-wrap: nowrap;
    overflow: auto;
  }
  .place-categories button {
    flex: none;
  }
}
</style>
