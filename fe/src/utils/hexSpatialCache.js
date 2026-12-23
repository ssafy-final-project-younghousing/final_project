import { cellToBoundary, gridDisk, latLngToCell, polygonToCells } from 'h3-js'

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

export function viewportToHexCells(bounds, resolution, maxCells = 72) {
  if (!bounds) return []
  const { swLat, swLng, neLat, neLng } = bounds
  const centerLat = (swLat + neLat) / 2
  const centerLng = (swLng + neLng) / 2
  const centerCell = latLngToCell(centerLat, centerLng, resolution)
  let cells
  try {
    const ring = [
      [swLat, swLng],
      [neLat, swLng],
      [neLat, neLng],
      [swLat, neLng],
      [swLat, swLng],
    ]
    cells = polygonToCells(ring, resolution)
  } catch {
    cells = []
  }
  if (cells.length === 0) {
    cells = gridDisk(centerCell, 1)
  } else if (!cells.includes(centerCell)) {
    cells.push(centerCell)
  }
  if (cells.length > maxCells) {
    const scored = cells.map((id) => {
      const [lat, lng] = cellToCenterApprox(id)
      return { id, dist: Math.hypot(lat - centerLat, lng - centerLng) }
    })
    scored.sort((a, b) => a.dist - b.dist)
    cells = scored.slice(0, maxCells).map((item) => item.id)
  }
  return [...new Set(cells)].sort()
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

export function createHexSpatialCache(maxEntries = 300, now = Date.now) {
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
      let cachedCount = 0
      for (const hexId of visibleCells) {
        const key = `${filterKey}:${hexId}`
        const entry = read(key)
        if (entry) {
          touch(key, entry)
          cachedCount++
          if (!entry.empty && entry.item) {
            cachedItems.push(entry.item)
          }
        } else {
          missingCells.push(hexId)
        }
      }
      return { cachedItems, cachedCount, missingCells }
    },
    putBatch(filterKey, requestedCells, returnedItems, etag = null) {
      const byId = new Map()
      for (const item of returnedItems || []) {
        byId.set(item.hexId, item)
      }
      for (const hexId of requestedCells || []) {
        const key = `${filterKey}:${hexId}`
        const item = byId.get(hexId) || null
        touch(key, { item, empty: !item, etag, expiresAt: now() + (item ? 300000 : 30000) })
      }
      if (etag) lastEtag = etag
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
