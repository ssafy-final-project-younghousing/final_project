import { expect, it } from 'vitest'
import { mount } from '@vue/test-utils'
import { createPinia } from 'pinia'
import DeveloperTools from '../dev/DeveloperTools.vue'
import PresentationDeck from '../dev/talk/PresentationDeck.vue'

it('DEV 도구의 마지막 버튼에서 발표자료를 새 탭으로 연다', () => {
  const tools = mount(DeveloperTools, {
    global: { plugins: [createPinia()], stubs: { RouterLink: true } },
  })
  const link = tools.get('a:last-child')
  expect(link.text()).toBe('3분용 발표자료')
  expect(link.attributes('href')).toBe('/presentation.html')
  expect(link.attributes('target')).toBe('_blank')
  tools.unmount()
})

it('발표 화면은 대본 없이 열리고 계약 시연에서 별도 목 프레임을 사용한다', async () => {
  const deck = mount(PresentationDeck)
  try {
    expect(deck.text()).not.toContain('대본')
    for (let i = 0; i < 4; i++) await deck.findAll('button')[1].trigger('click')
    expect(deck.get('iframe').attributes('name')).toBe('housing-talk')
    expect(deck.get('iframe').attributes('src')).toBe('/leases/1')
  } finally {
    deck.unmount()
  }
})
