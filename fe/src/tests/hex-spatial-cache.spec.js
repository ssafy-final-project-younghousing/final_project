import { describe, expect, it } from 'vitest'
import {
  buildHexGeoJson,
  createHexSpatialCache,
  evaluateBudgetState,
  viewportToHexCells,
  zoomToLod,
  placesToHexItems,
} from '../utils/hexSpatialCache.js'

const sampleBounds = {
  swLat: 36.3,
  swLng: 127.37,
  neLat: 36.35,
  neLng: 127.43,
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
    expect(cellsA.length).toBeLessThanOrEqual(72)

    const cache = createHexSpatialCache(50)
    const first = cache.diff('8:ALL:MONTHLY_RENT:12', cellsA)
    expect(first.cachedCount).toBe(0)
    expect(first.missingCells).toEqual(cellsA)

    cache.putBatch(
      '8:ALL:MONTHLY_RENT:12',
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
    const second = cache.diff('8:ALL:MONTHLY_RENT:12', cellsB)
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
  })
})
