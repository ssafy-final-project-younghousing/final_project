<script setup>
import { computed, ref, watch, onScopeDispose } from 'vue'
import { request } from '../../api/http.js'
import { query, getDongClusters } from '../../api/housing.js'
import { createLocationMap } from '../../utils/locationMapEngine.js'
import LoadingSkeleton from '../common/LoadingSkeleton.vue'
import mapPreview from '../../assets/housing/map-preview.png'
const props = defineProps({
  address: { type: String, default: '' },
  explore: Boolean,
  propertyType: { type: String, default: 'ALL' },
  leaseType: { type: String, default: 'MONTHLY_RENT' },
})
const emit = defineEmits(['select-dong', 'select-place'])
const target = ref(null),
  coordinates = ref(null),
  ready = ref(false),
  mapLoading = ref(false)
const message = ref('주소를 선택하면 위치를 확인할 수 있어요.'),
  clusterMessage = ref('')
const category = defineModel('category', { default: 'APT' })
const origin = ref(null)
const radius = computed(() => (category.value === 'OFFICETEL' ? 2000 : 1000))
const residential = computed(() => ['APT', 'OFFICETEL'].includes(category.value))
const selected = ref('')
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
const places = ref([]),
  placesBusy = ref(false),
  placesError = ref('')
const highlights = computed(() =>
  residential.value
    ? places.value.toSorted((a, b) => Number(Boolean(tradeFor(b))) - Number(Boolean(tradeFor(a))))
    : [],
)
defineExpose({ highlights, pick, price, tradeFor })
const placeSource = ref('')
const mapLink = computed(
  () =>
    coordinates.value &&
    `https://www.openstreetmap.org/?mlat=${coordinates.value.latitude}&mlon=${coordinates.value.longitude}#map=17/${coordinates.value.latitude}/${coordinates.value.longitude}`,
)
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
      node.getAttribute('aria-pressed') === 'true' ? 2 : node.querySelector('strong') ? 1 : 0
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
  places.value.forEach((place) => {
    const button = document.createElement('button')
    button.type = 'button'
    button.className = 'location-map-cluster'
    button.textContent = place.name
    button.setAttribute('aria-label', place.name + ' ' + price(place))
    button.title = place.name + ' ' + price(place)
    if (residential.value) {
      button.classList.add('building-marker')
      button.setAttribute('aria-pressed', String(selected.value === place.id))
      if (price(place)) {
        const amount = document.createElement('strong')
        amount.textContent = price(place)
        button.append(amount)
      }
    }
    button.addEventListener('click', () => pick(place))
    placeMarkers.push(map.addOverlay(place.latitude, place.longitude, button))
  })
  layoutMarkers()
}
async function loadPlaces() {
  placesController?.abort()
  clearPlaces()
  placeSource.value = ''
  places.value = []
  placesError.value = ''
  if (!coordinates.value) return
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
watch(() => props.leaseType, showPlaces)
function refreshCenter() {
  if (!ready.value || !map || !origin.value || !coordinates.value) return
  const b = map.bounds()
  const latitude = (b.swLat + b.neLat) / 2,
    longitude = (b.swLng + b.neLng) / 2
  if (Math.hypot(latitude - origin.value.latitude, longitude - origin.value.longitude) < 0.001)
    return
  if (latitude < 33 || latitude > 39 || longitude < 124 || longitude > 132) return
  origin.value = { latitude, longitude }
  void loadPlaces()
}
let controller,
  observer,
  map,
  idle,
  clusterController,
  clusterTimer,
  disposed = false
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
async function loadClusters() {
  if (!props.explore || !map || !ready.value) return
  clusterController?.abort()
  clusterController = new AbortController()
  const signal = clusterController.signal
  const bounds = map.bounds()
  clearOverlays()
  clusterMessage.value = '주변 동의 실거래를 확인하고 있어요.'
  try {
    const result = await getDongClusters(
      {
        ...bounds,
        propertyType: props.propertyType,
        leaseType: props.leaseType,
        months: 12,
        areaBucket: 'ALL',
      },
      signal,
    )
    if (signal.aborted || disposed) return
    result.items.forEach((item) => {
      const button = document.createElement('button')
      button.type = 'button'
      button.className = 'location-map-cluster'
      button.textContent = item.umdName + ' · ' + item.txCount + '건'
      button.setAttribute('aria-label', item.umdName + ' 실거래 ' + item.txCount + '건 보기')
      button.addEventListener('click', () => emit('select-dong', item))
      overlays.push(map.addOverlay(item.centerLat, item.centerLng, button))
    })
    clusterMessage.value = '동 중심의 12개월 실거래 통계예요. 현재 나온 매물 수가 아닙니다.'
  } catch {
    if (!signal.aborted)
      clusterMessage.value = '이 범위의 거래가 미수집 상태이거나 통계를 불러오지 못했어요.'
  }
}
watch(() => [props.propertyType, props.leaseType], loadClusters)
watch(
  () => props.address,
  (address, _previous, onCleanup) => {
    controller?.abort()
    if (!address || !ready.value) releaseMap()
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
    mapLoading.value = Boolean(address)
    coordinates.value = null
    placeSource.value = ''
    places.value = []
    placesError.value = ''
    placesBusy.value = false
    selected.value = ''
    clusterMessage.value = ''
    message.value = address ? '위치를 확인하고 있어요.' : '주소를 선택하면 위치를 확인할 수 있어요.'
    if (!address) return
    const timer = setTimeout(async () => {
      try {
        const result = await request('/addresses/coordinates' + query({ query: address }), {
          signal: abort.signal,
        })
        if (abort.signal.aborted || disposed) return
        origin.value = coordinates.value = result
        void loadPlaces()
        if (map) {
          map.recenter(result.latitude, result.longitude)
          message.value = map.provider + ' 지도 · 주소 검색 결과 위치'
          return
        }
        const engine = await createLocationMap(target.value, result, props.explore, abort.signal)
        if (abort.signal.aborted || disposed || !target.value) {
          engine?.destroy()
          return
        }
        map = engine
        observer = new ResizeObserver(() => {
          map?.resize()
          layoutMarkers()
        })
        observer.observe(target.value)
        ready.value = true
        message.value = map.provider + ' 지도 · 주소 검색 결과 위치'
        showPlaces()
        idle = () => {
          layoutMarkers()
          clearTimeout(clusterTimer)
          clusterTimer = setTimeout(() => {
            refreshCenter()
            loadClusters()
          }, 420)
        }
        if (props.explore) {
          map.onIdle(idle)
          void loadClusters()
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
    }, 350)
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
  <div v-if="explore" class="place-categories" aria-label="지도에 표시할 장소">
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
  <figure class="location-map" :class="{ explore, 'map-ready': ready, reserving: mapLoading }">
    <div v-if="mapLoading && !ready" class="map-skeleton">
      <LoadingSkeleton layout="map" label="지도와 주소 위치를 불러오고 있어요." />
    </div>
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
      <span v-if="residential && explore"
        >국토교통부 · 이번 달 동일 지번의 최근 신고가(만원) · 월세는 보증금 / 월 임대료</span
      >
      <span v-if="clusterMessage && !residential" role="status">{{ clusterMessage }}</span>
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
.location-map > img {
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
@media (max-width: 720px) {
  .location-map-canvas,
  .location-map > img {
    height: 260px;
  }
}
</style>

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
</style>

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
</style>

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
</style>

<style scoped>
.location-map.explore :is(.location-map-canvas, img) {
  height: clamp(390px, 56vh, 660px);
}
.location-map.explore figcaption {
  font-size: 14px;
}
.location-map :deep(.building-marker) {
  display: grid;
  gap: 3px;
  white-space: nowrap;
  border-radius: 12px;
  color: var(--text);
  background: white;
  border: 1px solid var(--border);
  padding: 8px 11px;
  font-size: 13px;
  line-height: 1.35;
}
.location-map :deep(.building-marker strong) {
  color: var(--primary-text);
  font-size: 15px;
}
.location-map :deep(.building-marker:is(:hover, [aria-pressed='true'])) {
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
@media (max-width: 720px) {
  .location-map.explore :is(.location-map-canvas, img) {
    height: 360px;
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

<style scoped>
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
</style>
