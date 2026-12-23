import { describe, expect, it } from 'vitest'
import { gridDisk, latLngToCell, polygonToCells } from 'h3-js'
import {
  aggregationVersionFor,
  buildHexGeoJson,
  cellIntersectsBounds,
  chunkCells,
  createHexSpatialCache,
  evaluateBudgetState,
  fetchHexChunks,
  placesToHexItems,
  viewportToHexCells,
  zoomToLod,
} from '../utils/hexSpatialCache.js'

const sampleBounds = {
  swLat: 36.3,
  swLng: 127.37,
  neLat: 36.35,
  neLng: 127.43,
}

/**
 * MapLibre Web Mercator(512px tile) 투영으로 북쪽 위(bearing 0), 기울기 0 기준 뷰포트 경계를 계산합니다.
 */
function mapLibreViewportBounds(centerLat, centerLng, zoom, widthPx, heightPx) {
  const worldSize = 512 * Math.pow(2, zoom)
  const lngToX = (lng) => ((lng + 180) / 360) * worldSize
  const latToY = (lat) => {
    const sin = Math.sin((lat * Math.PI) / 180)
    return (0.5 - Math.log((1 + sin) / (1 - sin)) / (4 * Math.PI)) * worldSize
  }
  const xToLng = (x) => (x / worldSize) * 360 - 180
  const yToLat = (y) => {
    const n = Math.PI - (2 * Math.PI * y) / worldSize
    return (180 / Math.PI) * Math.atan(0.5 * (Math.exp(n) - Math.exp(-n)))
  }
  const cx = lngToX(centerLng)
  const cy = latToY(centerLat)
  return {
    swLng: xToLng(cx - widthPx / 2),
    neLng: xToLng(cx + widthPx / 2),
    neLat: yToLat(cy - heightPx / 2),
    swLat: yToLat(cy + heightPx / 2),
  }
}

describe('H3 공간 캐시 및 LOD 엔진', () => {
  it('switches LOD resolution smoothly by zoom level', () => {
    expect(zoomToLod(11.2)).toMatchObject({ level: 'REGIONAL', resolution: 7, showPlaces: false })
    expect(zoomToLod(13.8)).toMatchObject({
      level: 'NEIGHBORHOOD',
      resolution: 8,
      showPlaces: false,
    })
    expect(zoomToLod(15.2)).toMatchObject({
      level: 'COMPLEX',
      resolution: 8,
      showPlaces: true,
      showHex: false,
    })
  })

  it('reproduces baseline viewport (36.3256, 127.3924, z=12.8, 957x618, H3 8) without truncation and verifies boundary intersection', () => {
    const bounds = mapLibreViewportBounds(36.3256, 127.3924, 12.8, 957, 618)
    const ring = [
      [bounds.swLat, bounds.swLng],
      [bounds.neLat, bounds.swLng],
      [bounds.neLat, bounds.neLng],
      [bounds.swLat, bounds.neLng],
      [bounds.swLat, bounds.swLng],
    ]
    const centerOnlyCells = polygonToCells(ring, 8)
    const overlappingCells = viewportToHexCells(bounds, 8)

    expect(centerOnlyCells.length).toBeGreaterThan(72)
    expect(overlappingCells.length).toBeGreaterThan(centerOnlyCells.length)

    // Independent geometric verification: check all neighbor cells around overlapping set
    const overlappingSet = new Set(overlappingCells)
    const missedIntersecting = []
    for (const id of overlappingCells) {
      for (const neighbor of gridDisk(id, 1)) {
        if (!overlappingSet.has(neighbor) && cellIntersectsBounds(neighbor, bounds)) {
          missedIntersecting.push(neighbor)
        }
      }
    }
    expect(missedIntersecting).toEqual([])

    // Verify chunking splits overlappingCells into <=72 chunks without duplicates
    const chunks = chunkCells(overlappingCells, 72)
    expect(chunks.length).toBe(Math.ceil(overlappingCells.length / 72))
    expect(chunks.every((c) => c.length <= 72)).toBe(true)
    expect(chunks.flat()).toEqual(overlappingCells)

    // Log exact reproduced counts for report verification
    console.info(
      `[FE-VIEWPORT-BASELINE] centerOnly=${centerOnlyCells.length} legacyCap=72 overlapping=${overlappingCells.length} chunks=${chunks.map((c) => c.length).join('+')}`,
    )
  })

  it('deduplicates cells, respects concurrency limit, handles abort and partial failure retry', async () => {
    const chunks = chunkCells(['c', 'a', 'b', 'a', 'd', 'e'], 2)
    expect(chunks).toEqual([
      ['a', 'b'],
      ['c', 'd'],
      ['e'],
    ])

    // Partial failure: chunk 1 fails, chunks 0 and 2 succeed; concurrency <= 2
    let active = 0
    let maxActive = 0
    const outcome = await fetchHexChunks({
      chunks,
      concurrency: 2,
      fetcher: async (chunk, idx) => {
        active++
        maxActive = Math.max(maxActive, active)
        await new Promise((r) => setTimeout(r, 10))
        active--
        if (idx === 1) throw new Error('network error')
        return { items: chunk.map((hexId) => ({ hexId })) }
      },
    })
    expect(maxActive).toBeLessThanOrEqual(2)
    expect(outcome.aborted).toBe(false)
    expect(outcome.succeeded).toHaveLength(2)
    expect(outcome.failedCells).toEqual(['c', 'd'])

    // Failed cells must NOT be cached as empty (distinguish failed/unqueried vs valid empty)
    const cache = createHexSpatialCache(100)
    const filterKey = `8:APARTMENT:MONTHLY_RENT:12:${aggregationVersionFor('APARTMENT')}`
    cache.putBatch(filterKey, ['a', 'b'], [{ hexId: 'a' }])
    expect(cache.statusOf(filterKey, 'a')).toBe('loaded')
    expect(cache.statusOf(filterKey, 'b')).toBe('empty')
    expect(cache.statusOf(filterKey, 'c')).toBe('unqueried')

    // Abort cancels remaining chunks
    const controller = new AbortController()
    controller.abort()
    const abortedOutcome = await fetchHexChunks({
      chunks,
      concurrency: 2,
      signal: controller.signal,
      fetcher: async () => ({ items: [] }),
    })
    expect(abortedOutcome.aborted).toBe(true)
    expect(abortedOutcome.succeeded).toHaveLength(0)
  })

  it('keeps unpriced buildings separate from reported trades', () => {
    const point = { latitude: 36.32, longitude: 127.4, address: '대전 중구 태평동 407' }
    const [cell] = placesToHexItems([
      point,
      { ...point, trades: [{ leaseType: 'JEONSE', depositManwon: 19000 }] },
    ])
    expect(cell).toMatchObject({ complexCount: 2, txCount: 0, pricedCount: 0 })
    expect(cell.dongs[0].umdName).toBe('태평동')
  })

  it('refreshes missing regions sooner than cells with trades', () => {
    let time = 0
    const cache = createHexSpatialCache(300, () => time)
    cache.putBatch('filter', ['a', 'b'], [{ hexId: 'a' }])
    time = 30000
    expect(cache.diff('filter', ['a', 'b']).missingCells).toEqual(['b'])
    time = 300000
    expect(cache.allForFilter('filter', ['a'])).toEqual([])
  })

  it('computes viewport H3 cells and fetches only missing delta cells', () => {
    const cellsA = viewportToHexCells(sampleBounds, 8)
    expect(cellsA.length).toBeGreaterThan(0)

    const cache = createHexSpatialCache(600)
    const filterKey = `8:ALL:MONTHLY_RENT:12:${aggregationVersionFor('ALL')}`
    const first = cache.diff(filterKey, cellsA)
    expect(first.cachedCount).toBe(0)
    expect(first.missingCells).toEqual(cellsA)

    cache.putBatch(
      filterKey,
      cellsA,
      cellsA.slice(0, 2).map((hexId, idx) => ({
        hexId,
        resolution: 8,
        txCount: 12 + idx,
        medianRentManwon: 40 + idx * 25,
        medianDepositManwon: 3000,
        dongs: [{ umdName: '태평동' }],
      })),
      'W/"test-etag"',
    )

    const shiftedBounds = {
      swLat: 36.305,
      swLng: 127.375,
      neLat: 36.355,
      neLng: 127.435,
    }
    const cellsB = viewportToHexCells(shiftedBounds, 8)
    const second = cache.diff(filterKey, cellsB)
    expect(second.cachedCount).toBeGreaterThan(0)
    expect(second.missingCells.length).toBeLessThan(cellsB.length)
  })

  it('evaluates monthly budget state and builds closed GeoJSON rings', () => {
    const cells = viewportToHexCells(sampleBounds, 8).slice(0, 2)
    const items = [
      {
        hexId: cells[0],
        resolution: 8,
        txCount: 15,
        medianRentManwon: 42,
        medianDepositManwon: 3000,
        dongs: [{ umdName: '태평동' }],
      },
      {
        hexId: cells[1],
        resolution: 8,
        txCount: 9,
        medianRentManwon: 75,
        medianDepositManwon: 5000,
        dongs: [{ umdName: '오류동' }],
      },
    ]
    expect(evaluateBudgetState(items[0], 'MONTHLY_RENT', 50)).toBe('within')
    expect(evaluateBudgetState(items[1], 'MONTHLY_RENT', 50)).toBe('over')
    expect(evaluateBudgetState(items[0], 'JEONSE', 50)).toBe('neutral')

    const geojson = buildHexGeoJson(items, {
      leaseType: 'MONTHLY_RENT',
      maxMonthlyBudgetManwon: 50,
      selectedHexId: cells[0],
    })
    expect(geojson.features).toHaveLength(2)
    expect(geojson.features[0].properties.budgetState).toBe('within')
    expect(geojson.features[0].properties.selected).toBe(true)
    expect(geojson.features[1].properties.budgetState).toBe('over')
    const ring = geojson.features[0].geometry.coordinates[0]
    expect(ring[0]).toEqual(ring.at(-1))
    expect(latLngToCell(36.3249977, 127.391213, 8)).toBe('8830e36a05fffff')
    expect(latLngToCell(36.32643, 127.39454, 8)).toBe('8830e36a01fffff')
  })
})
