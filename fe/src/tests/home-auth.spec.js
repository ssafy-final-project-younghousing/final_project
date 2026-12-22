import { expect, it } from 'vitest'
import { createMemoryHistory, createRouter } from 'vue-router'
import { installAuthNavigation } from '../router/index.js'

it('로그인 확인 중에도 공개 홈을 열고 보호 화면은 인증 결과를 기다린다', async () => {
  const component = { template: '<div />' }
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', name: 'home', component },
      { path: '/private', component, meta: { requiresAuth: true } },
      { path: '/login', name: 'login', component },
    ],
  })
  let finish
  const pending = new Promise((resolve) => { finish = resolve })
  const auth = { status: 'unknown', restore: () => pending }
  installAuthNavigation(router, auth)
  await router.push('/')
  expect(router.currentRoute.value.name).toBe('home')
  const next = router.push('/private')
  await new Promise((resolve) => setTimeout(resolve, 0))
  expect(router.currentRoute.value.name).toBe('home')
  auth.status = 'authenticated'
  finish()
  await next
  expect(router.currentRoute.value.path).toBe('/private')
})
