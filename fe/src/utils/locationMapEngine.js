import workerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?url'

const HEX_SOURCE_ID = 'hex-clusters'
const HEX_FILL_LAYER_ID = 'hex-fill'
const HEX_LINE_LAYER_ID = 'hex-line'
const HEX_LABEL_LAYER_ID = 'hex-label'

export function resolveMapStyle(styleMode = 'liberty') {
  if (styleMode === 'liberty') {
    return 'https://tiles.openfreemap.org/styles/liberty'
  }
  if (styleMode === 'positron') {
    return 'https://tiles.openfreemap.org/styles/positron'
  }
  return {
    version: 8,
    glyphs: 'https://tiles.openfreemap.org/fonts/{fontstack}/{range}.pbf',
    sources: {
      osm: {
        type: 'raster',
        tiles: ['https://tile.openstreetmap.org/{z}/{x}/{y}.png'],
        tileSize: 256,
        attribution:
          '&copy; <a href="https://www.openstreetmap.org/copyright" target="_blank" rel="noopener noreferrer">OpenStreetMap</a> contributors',
      },
    },
    layers: [
      {
        id: 'osm-detail-tiles',
        type: 'raster',
        source: 'osm',
        minzoom: 0,
        maxzoom: 19,
      },
    ],
  }
}

function preferKoreanLabels(map) {
  try {
    const layers = map.getStyle()?.layers || []
    for (const layer of layers) {
      if (layer.type !== 'symbol') continue
      const field = layer.layout?.['text-field']
      if (!field) continue
      const serialized = JSON.stringify(field)
      if (serialized.includes('name') && !serialized.includes('name:ko')) {
        map.setLayoutProperty(layer.id, 'text-field', [
          'coalesce',
          ['get', 'name:ko'],
          ['get', 'name'],
        ])
      }
    }
  } catch {
    // Keep provider labels if style layers cannot be rewritten.
  }
}

function applyHexLayers(map, geojson, { visible = true, opacity = 0.36, onSelectHex } = {}) {
  const data = geojson || { type: 'FeatureCollection', features: [] }
  const existing = map.getSource(HEX_SOURCE_ID)
  if (!existing) {
    map.addSource(HEX_SOURCE_ID, { type: 'geojson', data })
  } else {
    existing.setData(data)
  }
  const fillColor = [
    'case',
    ['==', ['get', 'budgetState'], 'within'],
    '#2563eb',
    ['==', ['get', 'budgetState'], 'over'],
    '#94a3b8',
    [
      'interpolate',
      ['linear'],
      ['get', 'intensity'],
      0,
      '#60a5fa',
      0.5,
      '#3157e8',
      1,
      '#1e3a8a',
    ],
  ]
  const fillOpacity = visible
    ? [
        'case',
        ['boolean', ['get', 'selected'], false],
        Math.min(0.62, opacity + 0.18),
        ['==', ['get', 'budgetState'], 'over'],
        Math.max(0.06, opacity * 0.25),
        opacity,
      ]
    : 0
  const lineColor = [
    'case',
    ['boolean', ['get', 'selected'], false],
    '#0f172a',
    ['==', ['get', 'budgetState'], 'within'],
    '#1d4ed8',
    ['==', ['get', 'budgetState'], 'over'],
    '#94a3b8',
    '#1e40af',
  ]
  const lineWidth = ['case', ['boolean', ['get', 'selected'], false], 3, 1.5]
  if (!map.getLayer(HEX_FILL_LAYER_ID)) {
    map.addLayer({
      id: HEX_FILL_LAYER_ID,
      type: 'fill',
      source: HEX_SOURCE_ID,
      paint: { 'fill-color': fillColor, 'fill-opacity': fillOpacity },
    })
  } else {
    map.setPaintProperty(HEX_FILL_LAYER_ID, 'fill-color', fillColor)
    map.setPaintProperty(HEX_FILL_LAYER_ID, 'fill-opacity', fillOpacity)
  }
  if (!map.getLayer(HEX_LINE_LAYER_ID)) {
    map.addLayer({
      id: HEX_LINE_LAYER_ID,
      type: 'line',
      source: HEX_SOURCE_ID,
      paint: {
        'line-color': lineColor,
        'line-width': lineWidth,
        'line-opacity': visible ? 0.85 : 0,
      },
    })
  } else {
    map.setPaintProperty(HEX_LINE_LAYER_ID, 'line-color', lineColor)
    map.setPaintProperty(HEX_LINE_LAYER_ID, 'line-width', lineWidth)
    map.setPaintProperty(HEX_LINE_LAYER_ID, 'line-opacity', visible ? 0.85 : 0)
  }
  if (!map.getLayer(HEX_LABEL_LAYER_ID)) {
    try {
      map.addLayer({
        id: HEX_LABEL_LAYER_ID,
        type: 'symbol',
        source: HEX_SOURCE_ID,
        layout: {
          'text-field': ['get', 'label'],
          'text-font': ['Noto Sans Regular'],
          'text-size': 12,
          'text-anchor': 'center',
          'text-allow-overlap': false,
          visibility: visible ? 'visible' : 'none',
        },
        paint: {
          'text-color': '#0f172a',
          'text-halo-color': '#ffffff',
          'text-halo-width': 1.8,
        },
      })
    } catch {
      // Glyph loading is optional for vector-less styles.
    }
  } else {
    map.setLayoutProperty(HEX_LABEL_LAYER_ID, 'visibility', visible ? 'visible' : 'none')
  }
  if (onSelectHex && !map.__hexClickBound) {
    map.__hexClickBound = true
    map.on('click', HEX_FILL_LAYER_ID, (event) => {
      const hexId = event.features?.[0]?.properties?.hexId
      if (hexId && map.__onSelectHex) map.__onSelectHex(hexId)
    })
    map.on('mouseenter', HEX_FILL_LAYER_ID, () => {
      map.getCanvas().style.cursor = 'pointer'
    })
    map.on('mouseleave', HEX_FILL_LAYER_ID, () => {
      map.getCanvas().style.cursor = ''
    })
  }
  map.__onSelectHex = onSelectHex || null
}

// MapLibre uses [longitude, latitude]. Leaflet uses the reverse order.
export async function createLocationMap(
  element,
  coordinates,
  explore,
  signal,
  { styleMode = 'liberty' } = {},
) {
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
      let currentStyle = styleMode
      let lastHex = { geojson: null, options: { visible: true, opacity: 0.36 } }
      map = new gl.Map({
        container: element,
        style: resolveMapStyle(currentStyle),
        center: [longitude, latitude],
        zoom: explore && coordinates.precision === 'DONG_CENTER' ? 13.8 : 15,
        minZoom: 9.5,
        maxZoom: 18.5,
        scrollZoom: true,
        touchZoomRotate: true,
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
      if (currentStyle === 'liberty') preferKoreanLabels(map)
      map.addControl(new gl.NavigationControl({ showCompass: false }))
      const pin = new gl.Marker({ color: '#3157e8' }).setLngLat([longitude, latitude]).addTo(map)
      return {
        get provider() {
          if (currentStyle === 'liberty') return 'MapLibre · Liberty 상세 벡터'
          if (currentStyle === 'positron') return 'MapLibre · Positron 심플'
          return 'MapLibre · OSM 상세 지도'
        },
        getZoom: () => map.getZoom(),
        onZoom: (callback) => map.on('zoom', callback),
        recenter(lat, lng) {
          pin.setLngLat([lng, lat])
          map.jumpTo({ center: [lng, lat] })
        },
        zoomTo(lat, lng, zoom) {
          map.easeTo({
            center: [lng, lat],
            zoom,
            duration: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 0 : 450,
          })
        },
        setStyle(nextStyle) {
          if (currentStyle === nextStyle) return
          currentStyle = nextStyle
          map.__hexClickBound = false
          map.setStyle(resolveMapStyle(nextStyle))
          map.once('style.load', () => {
            if (nextStyle === 'liberty') preferKoreanLabels(map)
            if (lastHex.geojson) applyHexLayers(map, lastHex.geojson, lastHex.options)
          })
        },
        setHexLayer(geojson, options = {}) {
          lastHex = { geojson, options }
          if (!map.isStyleLoaded()) {
            map.once('style.load', () => applyHexLayers(map, geojson, options))
            return
          }
          applyHexLayers(map, geojson, options)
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
  const map = L.map(element, {
    scrollWheelZoom: true,
    zoomControl: true,
    minZoom: 10,
    maxZoom: 19,
  }).setView([latitude, longitude], explore && coordinates.precision === 'DONG_CENTER' ? 14 : 15)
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
  let hexLayerGroup = null
  return {
    provider: 'OpenStreetMap',
    getZoom: () => map.getZoom(),
    onZoom: (callback) => map.on('zoomend', callback),
    recenter(lat, lng) {
      pin.setLatLng([lat, lng])
      map.panTo([lat, lng], { animate: false })
    },
    zoomTo(lat, lng, zoom) {
      map.setView([lat, lng], zoom, {
        animate: !window.matchMedia('(prefers-reduced-motion: reduce)').matches,
      })
    },
    setStyle() {
      // Leaflet fallback renders detailed OSM tiles directly.
    },
    setHexLayer(geojson, { visible = true, opacity = 0.36, onSelectHex } = {}) {
      if (hexLayerGroup) {
        hexLayerGroup.remove()
        hexLayerGroup = null
      }
      if (!visible || !geojson?.features?.length) return
      hexLayerGroup = L.geoJSON(geojson, {
        style: (feature) => {
          const { budgetState, selected } = feature.properties
          const fill =
            budgetState === 'within' ? '#2563eb' : budgetState === 'over' ? '#94a3b8' : '#3157e8'
          return {
            fillColor: fill,
            fillOpacity: selected
              ? Math.min(0.6, opacity + 0.16)
              : budgetState === 'over'
                ? Math.max(0.06, opacity * 0.25)
                : opacity,
            color: selected ? '#0f172a' : budgetState === 'over' ? '#94a3b8' : '#1d4ed8',
            weight: selected ? 3 : 1.5,
          }
        },
        onEachFeature: (feature, layer) => {
          layer.bindTooltip(feature.properties.label.replace('\n', ' · '), {
            direction: 'center',
          })
          layer.on('click', () => onSelectHex?.(feature.properties.hexId))
        },
      }).addTo(map)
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
    destroy() {
      hexLayerGroup?.remove()
      map.remove()
    },
  }
}
