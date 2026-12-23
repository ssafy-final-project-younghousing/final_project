import { expect, it } from 'vitest'
import { cleanAddress, homeName } from '../utils/homeDisplay.js'

it('저장 당시 검증용 이름과 중복 동을 원본 변경 없이 정리한다', () => {
  const card = { cardLabel: '배포검증_20261222', addressText: '대전 중구 태평동 태평동' }
  expect(homeName(card)).toBe('대전 중구 태평동')
  expect(card.cardLabel).toBe('배포검증_20261222')
  expect(homeName({ ...card, cardLabel: '삼부' })).toBe('삼부')
  expect(cleanAddress('대전 중구 태평동 554')).toBe('대전 중구 태평동 554')
})
