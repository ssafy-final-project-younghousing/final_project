import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?url'

// MapLibre uses [longitude, latitude]. Leaflet uses the reverse order.
export async function createLocationMap(element, coordinates, explore, signal) {
  const { latitude, longitude } = coordinates
  if (signal.aborted) return null
  if (!(latitude >= 33 && latitude <= 39 && longitude >= 124 && longitude <= 132))
    throw new RangeError('국내 주소 좌표를 확인해 주세요.')
  if (globalThis.WebGL2RenderingContext) {
    let map
    try {
      const [gl] = await Promise.all([
        import('maplibre-gl'),
        import('maplibre-gl/dist/maplibre-gl.css'),
      ])
      if (signal.aborted) return null
      gl.setWorkerUrl(workerUrl)
      map = new gl.Map({
        container: element,
        style: 'https://tiles.openfreemap.org/styles/positron',
        center: [longitude, latitude],
        zoom: explore && coordinates.precision === 'DONG_CENTER' ? 14.4 : 15,
        scrollZoom: false,
        dragRotate: false,
        pitchWithRotate: false,
      })
      await new Promise((resolve, reject) => {
        const fail = () => finish(false)
        const loaded = () => finish(true)
        const timer = setTimeout(fail, 6500)
        function finish(ok) {
          clearTimeout(timer)
          signal.removeEventListener('abort', fail)
          map.off('load', loaded)
          map.off('error', fail)
          if (ok) resolve()
          else reject(new Error('지도 초기화 실패'))
        }
        signal.addEventListener('abort', fail, { once: true })
        map.on('load', loaded)
        map.on('error', fail)
      })
      map.addControl(new gl.NavigationControl({ showCompass: false }))
      const pin = new gl.Marker({ color: '#3157e8' }).setLngLat([longitude, latitude]).addTo(map)
      return {
        provider: 'MapLibre · OpenFreeMap',
        recenter(lat, lng) {
          pin.setLngLat([lng, lat])
          map.jumpTo({ center: [lng, lat] })
        },
        addOverlay(lat, lng, content) {
          const wrapper = document.createElement('div')
          wrapper.className = 'location-poi-icon'
          wrapper.append(content)
          return new gl.Marker({ element: wrapper, anchor: 'bottom' })
            .setLngLat([lng, lat])
            .addTo(map)
        },
        focus(lat, lng) {
          map.easeTo({
            center: [lng, lat],
            zoom: Math.max(16, map.getZoom()),
            duration: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 0 : 500,
          })
        },
        bounds() {
          const b = map.getBounds()
          return {
            swLat: b.getSouth(),
            swLng: b.getWest(),
            neLat: b.getNorth(),
            neLng: b.getEast(),
          }
        },
        onIdle: (callback) => map.on('moveend', callback),
        resize: () => map.resize(),
        destroy() {
          pin.remove()
          map.remove()
        },
      }
    } catch {
      map?.remove()
      if (signal.aborted) return null
    }
  }
  const [module] = await Promise.all([import('leaflet'), import('leaflet/dist/leaflet.css')])
  if (signal.aborted) return null
  const L = module.default || module
  const map = L.map(element, { scrollWheelZoom: false, zoomControl: true }).setView(
    [latitude, longitude],
    15,
  )
  // 일반 브라우저 캐시와 Referer를 유지하며 현재 뷰포트만 요청합니다. 사전 수집/오프라인 저장 없음.
  L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
    maxZoom: 19,
    keepBuffer: 0,
    attribution:
      '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap</a> contributors',
  }).addTo(map)
  const pin = L.circleMarker([latitude, longitude], {
    radius: 9,
    color: '#ffffff',
    weight: 3,
    fillColor: '#3157e8',
    fillOpacity: 1,
  }).addTo(map)
  return {
    provider: 'OpenStreetMap',
    recenter(lat, lng) {
      pin.setLatLng([lat, lng])
      map.panTo([lat, lng], { animate: false })
    },
    addOverlay(lat, lng, content) {
      const marker = L.marker([lat, lng], {
        icon: L.divIcon({ html: content, className: 'location-poi-icon', iconSize: null }),
        keyboard: false,
      }).addTo(map)
      return { remove: () => marker.remove() }
    },
    focus(lat, lng) {
      map.setView([lat, lng], Math.max(map.getZoom(), 16), {
        animate: !window.matchMedia('(prefers-reduced-motion: reduce)').matches,
      })
    },
    bounds() {
      const bounds = map.getBounds(),
        sw = bounds.getSouthWest(),
        ne = bounds.getNorthEast()
      return { swLat: sw.lat, swLng: sw.lng, neLat: ne.lat, neLng: ne.lng }
    },
    onIdle: (callback) => map.on('moveend', callback),
    resize: () => map.invalidateSize({ pan: false }),
    destroy: () => map.remove(),
  }
}
