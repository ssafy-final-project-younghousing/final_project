<script setup>
import { ref, watch, onScopeDispose } from 'vue'
import { request } from '../../api/http.js'
import { query, getDongClusters } from '../../api/housing.js'
import { loadKakaoMaps } from '../../utils/kakaoMaps.js'
import mapPreview from '../../assets/housing/map-preview.png'
const props = defineProps({
  address: { type: String, default: '' },
  explore: Boolean,
  propertyType: { type: String, default: 'ALL' },
  leaseType: { type: String, default: 'MONTHLY_RENT' },
})
const emit = defineEmits(['select-dong'])
const target = ref(null),
  coordinates = ref(null),
  ready = ref(false)
const message = ref('주소를 선택하면 위치를 확인할 수 있어요.'),
  clusterMessage = ref('')
let controller,
  observer,
  map,
  kakao,
  idle,
  clusterController,
  clusterTimer,
  disposed = false
let overlays = []
function clearOverlays() {
  overlays.forEach((overlay) => overlay.setMap(null))
  overlays = []
}
function releaseMap() {
  if (map && idle && kakao) kakao.maps.event.removeListener(map, 'idle', idle)
  observer?.disconnect()
  clusterController?.abort()
  clearTimeout(clusterTimer)
  clearOverlays()
}
async function loadClusters() {
  if (!props.explore || !map || !ready.value) return
  clusterController?.abort()
  clusterController = new AbortController()
  const signal = clusterController.signal
  const bounds = map.getBounds(),
    sw = bounds.getSouthWest(),
    ne = bounds.getNorthEast()
  clearOverlays()
  clusterMessage.value = '주변 동의 실거래를 확인하고 있어요.'
  try {
    const result = await getDongClusters(
      {
        swLat: sw.getLat(),
        swLng: sw.getLng(),
        neLat: ne.getLat(),
        neLng: ne.getLng(),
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
      overlays.push(
        new kakao.maps.CustomOverlay({
          map,
          position: new kakao.maps.LatLng(item.centerLat, item.centerLng),
          content: button,
          yAnchor: 1.2,
        }),
      )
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
    releaseMap()
    const abort = new AbortController()
    controller = abort
    ready.value = false
    coordinates.value = null
    clusterMessage.value = ''
    message.value = address ? '위치를 확인하고 있어요.' : '주소를 선택하면 위치를 확인할 수 있어요.'
    if (!address) return
    const timer = setTimeout(async () => {
      try {
        const result = await request('/addresses/coordinates' + query({ query: address }), {
          signal: abort.signal,
        })
        if (abort.signal.aborted || disposed) return
        coordinates.value = result
        kakao = await loadKakaoMaps()
        if (abort.signal.aborted || disposed || !target.value) return
        const center = new kakao.maps.LatLng(result.latitude, result.longitude)
        map = new kakao.maps.Map(target.value, { center, level: props.explore ? 6 : 4 })
        new kakao.maps.Marker({ map, position: center })
        observer = new ResizeObserver(() => {
          map.relayout()
        })
        observer.observe(target.value)
        ready.value = true
        message.value = '확인된 주소 위치'
        idle = () => {
          clearTimeout(clusterTimer)
          clusterTimer = setTimeout(loadClusters, 250)
        }
        if (props.explore) {
          kakao.maps.event.addListener(map, 'idle', idle)
          void loadClusters()
        }
      } catch {
        if (!abort.signal.aborted)
          message.value = coordinates.value
            ? '확인된 위치는 지도 링크에서 열 수 있어요.'
            : '위치를 확인하지 못했어요. 주소를 다시 확인해 주세요.'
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
  <figure class="location-map">
    <div
      ref="target"
      class="location-map-canvas"
      :class="{ visible: ready }"
      aria-label="선택한 주소의 실제 위치"
    />
    <div v-if="!ready && coordinates" class="map-location">
      <strong>{{ coordinates.addressText }}</strong>
      <a class="button button-primary" :href="'https://map.kakao.com/link/map/' + encodeURIComponent(coordinates.addressText) + ',' + coordinates.latitude + ',' + coordinates.longitude" target="_blank" rel="noopener noreferrer">카카오맵에서 위치 보기 ↗</a>
    </div>
    <img v-else-if="!ready" :src="mapPreview" alt="지도 미리보기 예시" loading="lazy" />
    <figcaption>
      <span>{{ ready || coordinates ? message : '예시 지도 · ' + message }}</span><a
        v-if="coordinates && ready"
        :href="
          'https://map.kakao.com/link/map/' +
          encodeURIComponent(coordinates.addressText) +
          ',' +
          coordinates.latitude +
          ',' +
          coordinates.longitude
        "
        target="_blank"
        rel="noopener noreferrer"
        >지도에서 위치 확인 ↗</a
      >
      <span v-if="clusterMessage" role="status">{{ clusterMessage }}</span>
    </figcaption>
  </figure>
</template>
<style scoped>
.map-location { display:grid; justify-items:center; gap:16px; padding:40px 16px; text-align:center; }
.location-map {
  position: relative;
  margin: 0;
  border-radius: 16px;
  overflow: hidden;
  background: var(--primary-soft);
}
.location-map-canvas {
  width: 100%;
  height: 340px;
  position: absolute;
  visibility: hidden;
}
.location-map-canvas.visible {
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
