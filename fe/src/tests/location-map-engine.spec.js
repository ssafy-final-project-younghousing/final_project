import { afterEach, describe, expect, it } from 'vitest'
import { createLocationMap } from '../utils/locationMapEngine.js'
let engine
let element
afterEach(() => {
  engine?.destroy()
  element?.remove()
  engine = null
})
describe('독립 지도 공급자 전환', () => {
  it('uses Leaflet without WebGL, keeps attribution and releases markers', async () => {
    element = document.createElement('div')
    document.body.append(element)
    Object.defineProperties(element, { clientWidth: { value: 600 }, clientHeight: { value: 340 } })
    engine = await createLocationMap(
      element,
      { latitude: 37.484, longitude: 126.93 },
      false,
      new AbortController().signal,
    )
    expect(engine.provider).toBe('OpenStreetMap')
    expect(element.querySelector('.leaflet-control-attribution').textContent).toContain(
      'OpenStreetMap',
    )
    const button = document.createElement('button')
    button.textContent = '신림역'
    const marker = engine.addOverlay(37.484, 126.93, button)
    expect(element.querySelector('.location-poi-icon').textContent).toBe('신림역')
    expect(engine.bounds().swLat).toBeLessThan(37.484)
    marker.remove()
    expect(element.querySelector('.location-poi-icon')).toBeNull()
  })
  it('rejects swapped coordinates', async () => {
    await expect(
      createLocationMap(
        document.createElement('div'),
        { latitude: 127, longitude: 37 },
        false,
        new AbortController().signal,
      ),
    ).rejects.toThrow(RangeError)
  })
  it('does not create a map after its address request has been cancelled', async () => {
    const abort = new AbortController()
    abort.abort()
    element = document.createElement('div')
    expect(
      await createLocationMap(element, { latitude: 37.48, longitude: 126.93 }, false, abort.signal),
    ).toBeNull()
    expect(element.childElementCount).toBe(0)
  })
})
