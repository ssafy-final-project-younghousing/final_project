import { expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import PresentationDeck from '../dev/talk/PresentationDeck.vue'

it('발표 화면은 대본 없이 열리고 계약 시연에서 실제 계정의 계약 목록을 연다', async () => {
  const deck = mount(PresentationDeck)
  try {
    expect(deck.text()).not.toContain('대본')
    for (let i = 0; i < 4; i++) await deck.findAll('button')[1].trigger('click')
    expect(deck.get('iframe').attributes('name')).toBe('housing-talk')
    expect(deck.get('iframe').attributes('src')).toBe('/leases')
    expect(deck.text()).toContain('변경 사항이 서버에 저장됩니다')
  } finally {
    deck.unmount()
  }
})
