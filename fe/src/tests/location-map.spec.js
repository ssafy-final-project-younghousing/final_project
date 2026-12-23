import { afterEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import LocationMap from '../components/housing/LocationMap.vue'
import { createLocationMap } from '../utils/locationMapEngine.js'
import { request } from '../api/http.js'
vi.mock('../api/http.js', () => ({ request: vi.fn() }))
vi.mock('../utils/locationMapEngine.js', () => ({
  createLocationMap: vi.fn().mockRejectedValue(new Error('map unavailable')),
}))
const coordinates = {
  addressText: '서울 관악구 신림동',
  latitude: 37.48,
  longitude: 126.93,
  precision: 'DONG_CENTER',
}
let wrapper
afterEach(() => {
  wrapper?.unmount()
  vi.useRealTimers()
  vi.clearAllMocks()
  vi.unstubAllGlobals()
  createLocationMap.mockRejectedValue(new Error('map unavailable'))
})
async function render() {
  vi.useFakeTimers()
  wrapper = mount(LocationMap, { props: { address: coordinates.addressText } })
  await vi.advanceTimersByTimeAsync(400)
  await flushPromises()
}
describe('주변 생활 시설', () => {
  it('keeps real facility links and meter units when map SDK fails', async () => {
    request.mockImplementation((path) =>
      Promise.resolve(
        path.startsWith('/addresses')
          ? coordinates
          : {
              items: [
                {
                  id: '1',
                  name: '신림역',
                  address: '서울 관악구',
                  distanceMeters: 120,
                  latitude: 37.48,
                  longitude: 126.93,
                  sourceUrl: 'https://place.map.kakao.com/1',
                },
              ],
            },
      ),
    )
    await render()
    expect(wrapper.text()).toContain('신림역')
    expect(wrapper.text()).toContain('120m')
    expect(wrapper.text()).toContain('직선 거리')
    expect(wrapper.text()).toContain('동 중심 기준')
    expect(wrapper.find('a[href="https://place.map.kakao.com/1"]').exists()).toBe(true)
    await wrapper.findAll('.place-categories button').find(button => button.text() === '편의점').trigger('click')
    await flushPromises()
    expect(request.mock.calls.at(-1)[0]).toContain('category=CS2')
  })
  it('preserves SDK container classes when reactive map visibility changes', async () => {
    vi.stubGlobal(
      'ResizeObserver',
      class {
        observe() {}
        disconnect() {}
      },
    )
    const recenter = vi.fn()
    createLocationMap.mockImplementation(async (element) => {
      element.classList.add('leaflet-container')
      return { provider: 'OpenStreetMap', recenter, resize: vi.fn(), destroy: vi.fn(), addOverlay: vi.fn() }
    })
    request.mockImplementation((path) =>
      Promise.resolve(path.startsWith('/addresses') ? coordinates : { items: [] }),
    )
    await render()
    expect(wrapper.find('.location-map-canvas').classes()).toContain('leaflet-container')
    expect(wrapper.find('figure').classes()).toContain('map-ready')
    await wrapper.setProps({ address: '대전 중구 태평동' })
    expect(wrapper.find('figure').classes()).toContain('map-ready')
    await vi.advanceTimersByTimeAsync(400)
    await flushPromises()
    expect(createLocationMap).toHaveBeenCalledTimes(1)
    expect(recenter).toHaveBeenCalledOnce()
    expect(wrapper.find('.location-map-canvas').classes()).toContain('leaflet-container')
  })
  it('distinguishes provider failure from an empty search and supports retry', async () => {
    request.mockImplementation((path) =>
      path.startsWith('/addresses')
        ? Promise.resolve(coordinates)
        : Promise.reject(new Error('503')),
    )
    await render()
    expect(wrapper.find('[role="alert"]').text()).toContain('불러오지 못했어요')
    request.mockResolvedValue({ items: [] })
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(wrapper.text()).toContain('검색된 시설이 없어요')
  })
})
