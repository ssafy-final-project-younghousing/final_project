<script setup>
import { ref, watch, onScopeDispose } from 'vue'
import { request } from '../../api/http.js'
import { query } from '../../api/housing.js'
import mapPreview from '../../assets/housing/map-preview.png'
const props = defineProps({ address: { type: String, default: '' } })
const target = ref(null),
  coordinates = ref(null),
  ready = ref(false),
  message = ref('주소를 선택하면 위치를 확인할 수 있어요.')
let controller,
  observer,
  map,
  disposed = false
function sdk() {
  if (globalThis.kakao?.maps?.Map) return Promise.resolve(globalThis.kakao)
  const appkey = import.meta.env.VITE_KAKAO_MAP_APP_KEY
  if (!appkey) return Promise.reject(new Error('지도를 열어 정확한 위치를 확인해 주세요.'))
  return new Promise((resolve, reject) => {
    const script = document.createElement('script')
    script.src =
      'https://dapi.kakao.com/v2/maps/sdk.js?autoload=false&appkey=' + encodeURIComponent(appkey)
    script.onload = () => globalThis.kakao.maps.load(() => resolve(globalThis.kakao))
    script.onerror = () => reject(new Error('지도 공급자에 연결하지 못했어요.'))
    document.head.append(script)
  })
}
watch(
  () => props.address,
  async (address) => {
    controller?.abort()
    controller = new AbortController()
    const signal = controller.signal
    ready.value = false
    coordinates.value = null
    if (!address) return
    try {
      const result = await request('/addresses/coordinates' + query({ query: address }), { signal })
      if (signal.aborted || disposed) return
      coordinates.value = result
      const kakao = await sdk()
      if (signal.aborted || disposed || !target.value) return
      const center = new kakao.maps.LatLng(result.latitude, result.longitude)
      map = new kakao.maps.Map(target.value, { center, level: 4 })
      new kakao.maps.Marker({ map, position: center })
      observer?.disconnect()
      observer = new ResizeObserver(() => {
        map.relayout()
        map.setCenter(center)
      })
      observer.observe(target.value)
      ready.value = true
      message.value = 'Kakao Local에서 확인한 주소 위치'
    } catch {
      if (!signal.aborted)
        message.value = coordinates.value
          ? '확인된 위치는 지도 링크에서 열 수 있어요.'
          : '위치를 확인하지 못했어요. 주소를 다시 확인해 주세요.'
    }
  },
  { immediate: true },
)
onScopeDispose(() => {
  disposed = true
  controller?.abort()
  observer?.disconnect()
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
    <img v-if="!ready" :src="mapPreview" alt="지도 미리보기 예시" loading="lazy" />
    <figcaption>
      <span>{{ ready ? message : '예시 지도 · ' + message }}</span><a
        v-if="coordinates"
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
    </figcaption>
  </figure>
</template>
<style scoped>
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
