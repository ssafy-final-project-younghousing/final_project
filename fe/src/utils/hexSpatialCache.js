import {
  POLYGON_TO_CELLS_FLAGS,
  cellToBoundary,
  gridDisk,
  latLngToCell,
  polygonToCells,
  polygonToCellsExperimental,
} from 'h3-js'

export const DEFAULT_HEX_CHUNK_SIZE = 72
export const MAX_HEX_API_CELLS = 120
export const DEFAULT_HEX_CONCURRENCY = 2

export function aggregationVersionFor(propertyType) {
  if (propertyType === 'APARTMENT') return 'COMPLEX_V2'
  if (propertyType === 'ALL') return 'HYBRID_V2'
  return 'DONG_V1'
}

export function zoomToLod(zoom) {
  const z = Number.isFinite(zoom) ? zoom : 14
  if (z < 12.5) {
    return {
      level: 'REGIONAL',
      label: '광역 시세',
      resolution: 7,
      showHex: true,
      hexOpacity: 0.42,
      showPlaces: false,
    }
  }
  if (z < 14.5) {
    return {
      level: 'NEIGHBORHOOD',
      label: '생활권 시세',
      resolution: 8,
      showHex: true,
      hexOpacity: 0.36,
      showPlaces: false,
    }
  }
  return {
    level: 'COMPLEX',
    label: '단지 상세',
    resolution: 8,
    showHex: false,
    hexOpacity: 0,
    showPlaces: true,
  }
}

/**
 * 뷰포트 사각형과 경계가 겹치는 모든 H3 셀을 빠짐없이 반환합니다.
 * 기존 중심점 포함(polygonToCells) 및 72개 절단을 제거하고
 * h3-js containmentOverlapping 모드를 사용합니다.
 */
export function viewportToHexCells(bounds, resolution) {
  if (!bounds) return []
  const { swLat, swLng, neLat, neLng } = bounds
  const centerLat = (swLat + neLat) / 2
  const centerLng = (swLng + neLng) / 2
  const centerCell = latLngToCell(centerLat, centerLng, resolution)
  const ring = [
    [swLat, swLng],
    [neLat, swLng],
    [neLat, neLng],
    [swLat, neLng],
    [swLat, swLng],
  ]
  let cells
  try {
    cells = polygonToCellsExperimental(
      ring,
      resolution,
      POLYGON_TO_CELLS_FLAGS.containmentOverlapping,
    )
  } catch {
    try {
      cells = polygonToCells(ring, resolution)
    } catch {
      cells = []
    }
  }
  if (cells.length === 0) {
    cells = gridDisk(centerCell, 1)
  } else if (!cells.includes(centerCell)) {
    cells.push(centerCell)
  }
  return [...new Set(cells)].sort()
}

/**
 * 독립 기하학 검증용: H3 셀 육각형 폴리곤과 뷰포트 사각형이 교차하는지 판정합니다.
 */
export function cellIntersectsBounds(hexId, bounds) {
  if (!bounds) return false
  const { swLat, swLng, neLat, neLng } = bounds
  const ring = cellToBoundary(hexId)
  if (!ring.length) return false

  // 1. 셀 꼭짓점이 뷰포트 내부에 있는 경우
  for (const [lat, lng] of ring) {
    if (lat >= swLat && lat <= neLat && lng >= swLng && lng <= neLng) {
      return true
    }
  }
  // 2. 뷰포트 꼭짓점이 셀 폴리곤 내부에 있는 경우
  const rectCorners = [
    [swLat, swLng],
    [neLat, swLng],
    [neLat, neLng],
    [swLat, neLng],
  ]
  for (const [lat, lng] of rectCorners) {
    if (pointInPolygon(lat, lng, ring)) return true
  }
  // 3. 셀 변과 뷰포트 변이 교차하는 경우
  const rectEdges = [
    [rectCorners[0], rectCorners[1]],
    [rectCorners[1], rectCorners[2]],
    [rectCorners[2], rectCorners[3]],
    [rectCorners[3], rectCorners[0]],
  ]
  for (let i = 0; i < ring.length; i++) {
    const a = ring[i]
    const b = ring[(i + 1) % ring.length]
    for (const [c, d] of rectEdges) {
      if (segmentsIntersect(a, b, c, d)) return true
    }
  }
  return false
}

function pointInPolygon(lat, lng, ring) {
  let inside = false
  for (let i = 0, j = ring.length - 1; i < ring.length; j = i++) {
    const [yi, xi] = ring[i]
    const [yj, xj] = ring[j]
    const intersect = yi > lat !== yj > lat && lng < ((xj - xi) * (lat - yi)) / (yj - yi) + xi
    if (intersect) inside = !inside
  }
  return inside
}

function segmentsIntersect(a, b, c, d) {
  const ccw = (p1, p2, p3) =>
    (p3[0] - p1[0]) * (p2[1] - p1[1]) - (p2[0] - p1[0]) * (p3[1] - p1[1])
  const d1 = ccw(a, b, c)
  const d2 = ccw(a, b, d)
  const d3 = ccw(c, d, a)
  const d4 = ccw(c, d, b)
  return ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) && ((d3 > 0 && d4 < 0) || (d3 < 0 && d4 > 0))
}

/**
 * 캐시 미스 셀 목록을 중복 제거한 뒤 API 상한 이하의 청크로 분할합니다.
 */
export function chunkCells(cells, chunkSize = DEFAULT_HEX_CHUNK_SIZE) {
  const limit = Math.max(1, Math.min(chunkSize, MAX_HEX_API_CELLS))
  const unique = [...new Set((cells || []).filter(Boolean))].sort()
  const chunks = []
  for (let i = 0; i < unique.length; i += limit) {
    chunks.push(unique.slice(i, i + limit))
  }
  return chunks
}

/**
 * 분할된 셀 청크를 동시 요청 상한(concurrency) 내에서 병렬 요청합니다.
 * 취소(AbortSignal)와 부분 실패(failedCells)를 분리해 반환합니다.
 */
export async function fetchHexChunks({
  chunks,
  fetcher,
  concurrency = DEFAULT_HEX_CONCURRENCY,
  signal = null,
}) {
  const succeeded = []
  const failedChunks = []
  const failedCells = []
  let cursor = 0
  const workerCount = Math.min(Math.max(1, concurrency), chunks.length)

  async function worker() {
    while (cursor < chunks.length) {
      if (signal?.aborted) return
      const index = cursor++
      const chunk = chunks[index]
      try {
        const result = await fetcher(chunk, index)
        if (signal?.aborted) return
        succeeded.push({ index, chunk, result })
      } catch (error) {
        if (signal?.aborted || error?.name === 'AbortError') return
        failedChunks.push({ index, chunk, error })
        failedCells.push(...chunk)
      }
    }
  }

  await Promise.all(Array.from({ length: workerCount }, () => worker()))
  succeeded.sort((a, b) => a.index - b.index)
  return {
    aborted: Boolean(signal?.aborted),
    succeeded,
    failedChunks,
    failedCells: [...new Set(failedCells)].sort(),
  }
}

function cellToCenterApprox(hexId) {
  const ring = cellToBoundary(hexId)
  let lat = 0
  let lng = 0
  for (const [y, x] of ring) {
    lat += y
    lng += x
  }
  return [lat / ring.length, lng / ring.length]
}

export function createHexSpatialCache(maxEntries = 600, now = Date.now) {
  const store = new Map()
  let lastEtag = null

  function touch(key, value) {
    store.delete(key)
    store.set(key, value)
    while (store.size > maxEntries) {
      const oldest = store.keys().next().value
      store.delete(oldest)
    }
  }

  function read(key) {
    const entry = store.get(key)
    if (!entry || now() < entry.expiresAt) return entry
    store.delete(key)
  }

  return {
    diff(filterKey, visibleCells) {
      const cachedItems = []
      const missingCells = []
      const emptyCells = []
      let cachedCount = 0
      const uniqueVisible = [...new Set(visibleCells || [])]
      for (const hexId of uniqueVisible) {
        const key = `${filterKey}:${hexId}`
        const entry = read(key)
        if (entry) {
          touch(key, entry)
          cachedCount++
          if (!entry.empty && entry.item) {
            cachedItems.push(entry.item)
          } else if (entry.empty) {
            emptyCells.push(hexId)
          }
        } else {
          missingCells.push(hexId)
        }
      }
      return { cachedItems, cachedCount, emptyCells, missingCells }
    },
    putBatch(filterKey, requestedCells, returnedItems, etag = null) {
      const byId = new Map()
      for (const item of returnedItems || []) {
        byId.set(item.hexId, item)
      }
      for (const hexId of requestedCells || []) {
        const key = `${filterKey}:${hexId}`
        const item = byId.get(hexId) || null
        touch(key, {
          item,
          empty: !item,
          status: item ? 'loaded' : 'empty',
          etag,
          expiresAt: now() + (item ? 300000 : 30000),
        })
      }
      if (etag) lastEtag = etag
    },
    statusOf(filterKey, hexId) {
      const entry = read(`${filterKey}:${hexId}`)
      if (!entry) return 'unqueried'
      return entry.empty ? 'empty' : 'loaded'
    },
    allForFilter(filterKey, visibleCells) {
      const items = []
      for (const hexId of visibleCells || []) {
        const entry = read(`${filterKey}:${hexId}`)
        if (entry && !entry.empty && entry.item) {
          items.push(entry.item)
        }
      }
      return items
    },
    get etag() {
      return lastEtag
    },
    size() {
      return store.size
    },
    clear() {
      store.clear()
      lastEtag = null
    },
  }
}

export function formatManwonShort(amount) {
  if (amount == null || !Number.isFinite(amount)) return '-'
  if (amount >= 10000) {
    const eok = amount / 10000
    return `${Number.isInteger(eok) ? eok : eok.toFixed(1)}억`
  }
  return `${Math.round(amount).toLocaleString('ko-KR')}만`
}

export function evaluateBudgetState(item, leaseType, maxMonthlyBudgetManwon) {
  if (!maxMonthlyBudgetManwon || leaseType === 'JEONSE') return 'neutral'
  const rent =
    leaseType === 'MONTHLY_RENT' ? item.medianRentManwon : item.wolseSummary?.medianRentManwon
  if (rent == null) return 'neutral'
  return rent <= maxMonthlyBudgetManwon ? 'within' : 'over'
}

export function placesToHexItems(
  places,
  { resolution = 8, leaseType = 'MONTHLY_RENT', maxMonthlyBudgetManwon = null } = {},
) {
  if (!places?.length) return []
  const buckets = new Map()
  for (const place of places) {
    if (!Number.isFinite(place.latitude) || !Number.isFinite(place.longitude)) continue
    const hexId = latLngToCell(place.latitude, place.longitude, resolution)
    let bucket = buckets.get(hexId)
    if (!bucket) {
      bucket = { hexId, places: [], rents: [], deposits: [], dongs: new Set() }
      buckets.set(hexId, bucket)
    }
    bucket.places.push(place)
    const trade = place.trades?.find((t) => t.leaseType === leaseType)
    if (trade) {
      if (trade.monthlyRentManwon != null) bucket.rents.push(trade.monthlyRentManwon)
      if (trade.depositManwon != null) bucket.deposits.push(trade.depositManwon)
    }
    const dongMatch = place.address?.match(/([가-힣0-9]+동)(?=\s|$)/)
    if (dongMatch) bucket.dongs.add(dongMatch[1])
  }
  const median = (arr) => {
    if (!arr.length) return null
    const sorted = [...arr].sort((a, b) => a - b)
    return sorted[Math.floor((sorted.length - 1) / 2)]
  }
  const items = []
  for (const bucket of buckets.values()) {
    const [centerLat, centerLng] = cellToCenterApprox(bucket.hexId)
    const medianRent = median(bucket.rents)
    const medianDeposit = median(bucket.deposits)
    const pricedCount = leaseType === 'JEONSE' ? bucket.deposits.length : bucket.rents.length
    const budgetMatched =
      maxMonthlyBudgetManwon && leaseType !== 'JEONSE'
        ? bucket.rents.filter((r) => r <= maxMonthlyBudgetManwon).length
        : null
    items.push({
      hexId: bucket.hexId,
      resolution,
      centerLat,
      centerLng,
      txCount: pricedCount,
      complexCount: bucket.places.length,
      pricedCount,
      budgetMatched,
      medianDepositManwon: medianDeposit,
      medianRentManwon: medianRent,
      p25RentManwon: null,
      p75RentManwon: null,
      wolseSummary: {
        txCount: bucket.rents.length,
        medianDepositManwon: medianDeposit,
        medianRentManwon: medianRent,
      },
      jeonseSummary: {
        txCount: leaseType === 'JEONSE' ? bucket.deposits.length : 0,
        medianDepositManwon: leaseType === 'JEONSE' ? medianDeposit : null,
        medianRentManwon: 0,
      },
      dongs: [...bucket.dongs].map((umdName) => ({
        bjdCode: '',
        sggCode: '',
        umdName,
        txCount: pricedCount,
      })),
      sampleStatus: pricedCount >= 3 ? 'NORMAL' : 'INSUFFICIENT',
    })
  }
  return items
}

export function buildHexGeoJson(
  items,
  { leaseType = 'MONTHLY_RENT', maxMonthlyBudgetManwon = null, selectedHexId = null } = {},
) {
  const rents = (items || [])
    .map((item) =>
      leaseType === 'JEONSE'
        ? (item.medianDepositManwon ?? item.jeonseSummary?.medianDepositManwon)
        : (item.medianRentManwon ?? item.wolseSummary?.medianRentManwon),
    )
    .filter((value) => typeof value === 'number' && Number.isFinite(value))
  const minVal = rents.length ? Math.min(...rents) : 0
  const maxVal = rents.length ? Math.max(...rents) : 1
  const span = Math.max(1, maxVal - minVal)

  const features = (items || []).map((item) => {
    const ring = cellToBoundary(item.hexId, true)
    const first = ring[0]
    const last = ring.at(-1)
    if (first && last && (first[0] !== last[0] || first[1] !== last[1])) {
      ring.push([...first])
    }
    const metric =
      leaseType === 'JEONSE'
        ? (item.medianDepositManwon ?? item.jeonseSummary?.medianDepositManwon)
        : (item.medianRentManwon ?? item.wolseSummary?.medianRentManwon)
    const intensity = metric != null ? Math.min(1, Math.max(0.1, (metric - minVal) / span)) : 0.35
    const countText =
      item.budgetMatched != null && item.pricedCount > 0
        ? `${item.budgetMatched} / ${item.pricedCount}단지`
        : `${item.txCount}건`
    const label =
      leaseType === 'JEONSE'
        ? `전세 ${formatManwonShort(metric)}\n${countText}`
        : `월 ${formatManwonShort(metric)}\n${countText}`
    const dongsLabel = (item.dongs || [])
      .map((d) => d.umdName)
      .slice(0, 3)
      .join(', ')
    return {
      type: 'Feature',
      id: item.hexId,
      properties: {
        hexId: item.hexId,
        resolution: item.resolution,
        txCount: item.txCount,
        medianRentManwon: item.medianRentManwon ?? item.wolseSummary?.medianRentManwon ?? null,
        medianDepositManwon:
          item.medianDepositManwon ?? item.jeonseSummary?.medianDepositManwon ?? null,
        cacheStatus: item.cacheStatus ?? null,
        label: item.cacheStatus ? item.hexId : label,
        dongsLabel,
        budgetState: evaluateBudgetState(item, leaseType, maxMonthlyBudgetManwon),
        intensity,
        selected: item.hexId === selectedHexId,
      },
      geometry: {
        type: 'Polygon',
        coordinates: [ring],
      },
    }
  })

  return {
    type: 'FeatureCollection',
    features,
  }
}
