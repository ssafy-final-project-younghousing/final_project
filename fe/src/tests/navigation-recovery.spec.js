import { it, expect, vi } from 'vitest'
import { mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { failedPage, installRouteRecovery } from '../router/recovery.js'
import UserAvatar from '../components/common/UserAvatar.vue'

it('배포로 사라진 페이지 파일은 목적지에서 한 번만 다시 불러온다', async () => {
  const error = new TypeError('Failed to fetch dynamically imported module: /assets/old.js')
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: {} },
      { path: '/support/profile', component: () => Promise.reject(error) },
      { path: '/other', component: () => Promise.reject(new Error('unrelated')) },
    ],
  })
  const location = { href: 'https://example.org/', origin: 'https://example.org', assign: vi.fn() }
  sessionStorage.clear()
  installRouteRecovery(router, { location, sessionStorage })
  await expect(router.push('/other')).rejects.toThrow('unrelated')
  expect(location.assign).not.toHaveBeenCalled()
  for (let i = 0; i < 2; i++) {
    await expect(router.push('/support/profile?from=home#age')).rejects.toThrow(error)
  }
  expect(location.assign).toHaveBeenCalledExactlyOnceWith(
    'https://example.org/support/profile?from=home#age',
  )
  expect(failedPage.value).toBe('https://example.org/support/profile?from=home#age')
  await router.push('/')
  expect(failedPage.value).toBe('')
  sessionStorage.clear()
})

it('프로필 배경은 7색이고 같은 계정은 이름이 바뀌어도 색을 유지한다', async () => {
  const avatar = mount(UserAvatar, { props: { name: '사회초년생', userId: 1 } })
  const color = () => avatar.element.style.backgroundColor
  const first = color()
  await avatar.setProps({ name: '새 이름' })
  expect(color()).toBe(first)
  const colors = new Set()
  for (let userId = 1; userId <= 40; userId++) {
    await avatar.setProps({ userId })
    colors.add(color())
  }
  expect(colors.size).toBe(7)
  avatar.unmount()
})
