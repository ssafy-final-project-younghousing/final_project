import { it, expect } from 'vitest'
import { contextualQuestion } from '../utils/supportQuestion.js'
import { homeName } from '../utils/lease.js'
it('집에서 넘어온 질문에는 지역과 임대 유형만 포함한다', () => {
  const store = {
    policyFilters: { regionSido: '대전', regionSigungu: '중구' },
    supportHome: { home: { leaseType: 'MONTHLY_RENT', addressText: '태평동 123' } },
  }
  expect(contextualQuestion('신청 방법', store)).toBe(
    '검색 조건(대전 중구, 월세) 기준으로 신청 방법',
  )
})
it('추가한 조건을 반영하고 질문 길이 제한을 지킨다', () => {
  const store = { policyFilters: { ageBand: 'AGE_19_34', isHomeless: true } }
  expect(contextualQuestion('신청 방법', store)).toContain('19~34세, 무주택')
  expect(contextualQuestion('가'.repeat(500), store)).toBe('가'.repeat(500))
})
it('검증용 이름만 주소로 대체한다', () => {
  expect(homeName({ cardLabel: '배포검증_20261222', addressText: '태평동' })).toBe('태평동')
  expect(homeName({ cardLabel: '첫 집' })).toBe('첫 집')
})
