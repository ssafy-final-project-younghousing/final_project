import { beforeEach, afterEach, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import LoginView from '../views/auth/LoginView.vue'
import { getHexClusters, listHomes } from '../api/housing.js'
import { listLeases } from '../api/leases.js'
import { listConsultations } from '../api/consultations.js'
import { getPolicies } from '../api/support.js'
import { useAuthStore } from '../stores/auth.js'
import { configureHttpAuth, request } from '../api/http.js'

beforeEach(() => {
  localStorage.clear()
  setActivePinia(createPinia())
  vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new Error('Backend is deliberately offline')))
})
afterEach(() => {
  configureHttpAuth(null)
  vi.unstubAllGlobals()
  vi.unstubAllEnvs()
})

it('실제 API 개발 모드는 새로고침 후에도 로컬 사용자로 복원한다', async () => {
  vi.stubEnv('VITE_DEV_USER_ID', '1')
  vi.stubEnv('VITE_LOCAL_API', 'true')
  localStorage.setItem('housing-dev-real-api-v1', 'on')
  const auth = useAuthStore()
  configureHttpAuth(auth)
  const profile = { userId: 1, nickname: 'Local Dev' }
  fetch.mockResolvedValueOnce({
    ok: true,
    status: 200,
    json: async () => ({ data: profile }),
  })

  await auth.restore()

  expect(auth.status).toBe('authenticated')
  expect(auth.user).toEqual(profile)
  const [, options] = fetch.mock.calls.at(-1)
  expect(new Headers(options.headers).get('X-Dev-User-Id')).toBe('1')
})
it('로컬 화면에 카카오 로그인만 표시한다', async () => {
  const pinia = createPinia()
  setActivePinia(pinia)
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/login', name: 'login', component: LoginView },
      { path: '/leases', name: 'leases', component: { template: '<div>내 계약</div>' } },
      { path: '/', name: 'home', component: { template: '<div>홈</div>' } },
    ],
  })
  await router.push('/login')
  const wrapper = mount(LoginView, { global: { plugins: [pinia, router] } })
  try {
    await flushPromises()
    expect(wrapper.findAll('button').map((button) => button.text())).toEqual(['카카오 로그인'])
  } finally {
    wrapper.unmount()
  }
})

it('기존 개발 사용자 설정이 있어도 기본 로그인은 쿠키 세션으로 복원한다', async () => {
  vi.stubEnv('VITE_DEV_USER_ID', '1')
  vi.stubEnv('VITE_LOCAL_API', 'false')
  localStorage.setItem('housing-dev-real-api-v1', 'on')
  const auth = useAuthStore()
  configureHttpAuth(auth)
  await auth.restore()
  expect(auth.devUserId).toBeNull()
  expect(auth.status).toBe('anonymous')
  expect(fetch.mock.calls[0][0]).toContain('/auth/refresh')
})

it.each([
  ['집 찾기', listHomes, '/api/home-cards?page=0&size=20'],
  ['정책', () => getPolicies({}), '/api/policies/recommendations?page=0&size=20'],
  ['계약', listLeases, '/api/leases'],
  ['상담', () => listConsultations(42), '/api/leases/42/consultations'],
])('%s 조회는 예전 브라우저 데이터가 남아 있어도 서버 응답을 사용한다', async (_, call, url) => {
  localStorage.setItem('housing-dev-mock-data-v1', '{}')
  fetch.mockResolvedValueOnce(Response.json({ data: { items: [{ id: 98 }] } }))
  const result = await call()
  expect(result.items ?? result).toEqual([{ id: 98 }])
  expect(fetch).toHaveBeenCalledWith(url, expect.objectContaining({ credentials: 'same-origin' }))
})
it('서버 연결 실패 시 예시 응답을 표시하지 않는다', async () => {
  await expect(request('/leases')).rejects.toMatchObject({ status: 0 })
})
it('육각 시세는 서버에 ETag를 전달하고 304를 유지한다', async () => {
  fetch.mockResolvedValueOnce(new Response(null, { status: 304 }))
  await expect(getHexClusters({ resolution: 8 }, { etag: '"v1"' })).resolves.toEqual({
    notModified: true,
    etag: '"v1"',
  })
  const [url, options] = fetch.mock.calls[0]
  expect(url).toBe('/api/map/hex-clusters?resolution=8')
  expect(options.headers.get('If-None-Match')).toBe('"v1"')
})
it('쿠키 복원 후 서버 프로필을 읽고 로그아웃도 서버에 요청한다', async () => {
  const auth = useAuthStore()
  configureHttpAuth(auth)
  fetch
    .mockResolvedValueOnce(Response.json({ data: { accessToken: 'session' } }))
    .mockResolvedValueOnce(Response.json({ data: { userId: 7 } }))
    .mockResolvedValueOnce(new Response(null, { status: 204 }))
  await auth.restore()
  expect(auth.user.userId).toBe(7)
  expect(fetch.mock.calls[1][1].headers.get('Authorization')).toBe('Bearer session')
  await auth.logout()
  expect(fetch.mock.calls.map(([url]) => url)).toEqual([
    '/api/auth/refresh',
    '/api/users/me',
    '/api/auth/logout',
  ])
  expect(auth.user).toBeNull()
})
