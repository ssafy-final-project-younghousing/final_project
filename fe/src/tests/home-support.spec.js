import { beforeEach, expect, it } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { useHousingStore } from '../stores/housing.js'
import { homeRegion } from '../utils/homeRegion.js'

beforeEach(() => setActivePinia(createPinia()))

it('지번을 정책 API의 시도와 시군구로 변환하고 모호한 주소는 제외한다', () => {
  expect(homeRegion('대전 중구 태평동 407')).toEqual({
    regionSido: '대전광역시',
    regionSigungu: '중구',
  })
  expect(homeRegion('경기 성남시 분당구 정자동')).toEqual({
    regionSido: '경기도',
    regionSigungu: '성남시',
  })
  expect(homeRegion('충북 청주시')).toEqual({ regionSido: '충청북도', regionSigungu: '청주시' })
  expect(homeRegion('세종특별자치시 나성동')).toEqual({
    regionSido: '세종특별자치시',
    regionSigungu: null,
  })
  expect(homeRegion('중구 태평동')).toBeNull()
})

it('집 기준 탐색은 개인 프로필을 덮어쓰지 않고 원래 단계로 돌아온다', () => {
  const store = useHousingStore()
  Object.assign(store.profile, {
    regionSido: '서울특별시',
    regionSigungu: '강남구',
    bjdCode: '1168010100',
    ageBand: 'AGE_19_34',
  })
  store.exploreSupport({ addressText: '대전 중구 태평동 407', leaseType: 'JEONSE' }, '/homes/new', {
    step: 2,
    index: 1,
  })
  expect(store.supportProfile).toMatchObject({
    regionSido: '대전광역시',
    regionSigungu: '중구',
    bjdCode: null,
    ageBand: 'AGE_19_34',
  })
  expect(store.policyFilters).toEqual({ regionSido: '대전광역시', regionSigungu: '중구' })
  store.supportHome.regionOnly = false
  expect(store.policyFilters.ageBand).toBe('AGE_19_34')
  store.supportProfile.ageBand = 'AGE_35_39'
  store.leaveSupport('/homes/new')
  expect(store.resumeHome).toMatchObject({ step: 2, index: 1 })
  expect(store.supportProfile).toMatchObject({ regionSido: '서울특별시', ageBand: 'AGE_19_34' })
})

it('다른 집이나 다른 화면으로 이동하면 이전 집의 조건을 연결하지 않는다', () => {
  const store = useHousingStore()
  store.exploreSupport({ addressText: '대전 서구 용문동' }, '/homes/new', { step: 2 })
  store.leaveSupport('/homes')
  expect(store.resumeHome).toBeNull()
  expect(store.supportHome).toBeNull()
})
