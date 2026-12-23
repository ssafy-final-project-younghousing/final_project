import { beforeEach, afterEach, describe, expect, it, vi } from 'vitest'
import { createPinia, setActivePinia } from 'pinia'
import { mount, flushPromises } from '@vue/test-utils'
import { createRouter, createMemoryHistory } from 'vue-router'
import DeveloperTools from '../dev/DeveloperTools.vue'
import LoginView from '../views/auth/LoginView.vue'
import { activateMockMode, mockRequest } from '../dev/mockApi.js'
import { developerMockMode, setDeveloperMockMode } from '../dev/session.js'
import { useAuthStore } from '../stores/auth.js'
import { configureHttpAuth, request } from '../api/http.js'

beforeEach(() => {
  localStorage.clear()
  setActivePinia(createPinia())
  setDeveloperMockMode(false)
  activateMockMode({ reset: true })
  vi.stubGlobal('fetch', vi.fn().mockRejectedValue(new Error('Backend is deliberately offline')))
})
afterEach(() => {
  setDeveloperMockMode(false)
  configureHttpAuth(null)
  vi.unstubAllGlobals()
  vi.unstubAllEnvs()
})

describe('backend-free developer mode', () => {
  it('버튼 로그인 동작으로 사용자·집·계약·상담 결과를 준비한다', async () => {
    const auth = useAuthStore()
    configureHttpAuth(auth)
    await auth.enterDeveloperMode()
    expect(auth.status).toBe('authenticated')
    expect(auth.canRefresh).toBe(false)
    expect((await request('/home-cards')).items).toHaveLength(1)
    expect((await request('/leases')).items).toHaveLength(1)
    const result = await request('/consultations/1')
    expect(result.status).toBe('COMPLETED')
    expect(result.analysis.modelVersion).toBe('dev-mock')
    expect(fetch).not.toHaveBeenCalled()
  })
  it('새 auth 스토어에서도 로그인과 수정한 목 데이터를 복원한다', async () => {
    await mockRequest('/leases/1', { method: 'PATCH', json: { revision: 0, monthlyRent: 50000 } })
    setActivePinia(createPinia())
    const auth = useAuthStore()
    await auth.restore()
    expect(auth.user.nickname).toBe('브라우저 개발 사용자')
    expect((await mockRequest('/leases/1')).currentTerms.monthlyRent).toBe(50000)
    expect(
      JSON.parse(localStorage.getItem('housing-dev-mock-data-v1')).leases[0].currentTerms
        .monthlyRent,
    ).toBe(50000)
    expect(fetch).not.toHaveBeenCalled()
  })
  it('계약 갱신·반환금 저장과 삭제가 화면에 반영되는 값을 돌려준다', async () => {
    await mockRequest('/leases/1/versions', {
      method: 'POST',
      json: {
        revision: 0,
        deposit: 50000000,
        monthlyRent: 0,
        startDate: '2027-01-01',
        endDate: '2028-12-31',
      },
    })
    const refund = await mockRequest('/leases/1/refunds', {
      method: 'POST',
      json: { amount: 5000000, paidOn: '2026-12-21' },
    })
    expect(refund.remaining).toBe(5000000)
    await mockRequest('/leases/1/refunds/' + refund.refundId, { method: 'DELETE' })
    expect((await mockRequest('/leases/1')).remaining).toBe(10000000)
    expect((await mockRequest('/leases/1')).versions).toHaveLength(2)
  })
  it('새 상담 질문부터 결과와 목 대화까지 실제 모델 없이 진행한다', async () => {
    let current = await mockRequest('/leases/1/consultations', {
      method: 'POST',
      json: { moveOutDate: '2026-12-31' },
    })
    while (current.question) {
      current = await mockRequest(`/consultations/${current.caseId}/answers`, {
        method: 'POST',
        json: { questionId: current.question.questionId, unknown: true },
      })
    }
    expect(current.status).toBe('COMPLETED')
    const reply = await mockRequest(`/consultations/${current.caseId}/messages`, {
      method: 'POST',
      json: { question: '준비 서류' },
    })
    expect(reply.answer).toContain('개발 목 답변')
    expect(fetch).not.toHaveBeenCalled()
  })
  it('지원하지 않는 목 요청을 실제 서버로 보내지 않는다', async () => {
    const auth = useAuthStore()
    await auth.enterDeveloperMode()
    configureHttpAuth(auth)
    await expect(
      request('/unsupported-write', { method: 'POST', json: { value: 1 } }),
    ).rejects.toMatchObject({ status: 404 })
    expect(fetch).not.toHaveBeenCalled()
  })
  it('목 로그아웃 후 새로고침에서도 로그아웃 상태이며 다시 클릭해 시작할 수 있다', async () => {
    let auth = useAuthStore()
    await auth.enterDeveloperMode()
    await auth.logout()
    setActivePinia(createPinia())
    auth = useAuthStore()
    await auth.restore()
    expect(auth.status).toBe('anonymous')
    await auth.enterDeveloperMode()
    expect(auth.status).toBe('authenticated')
    expect(fetch).not.toHaveBeenCalled()
  })
  it('초기화는 브라우저 목 데이터만 복구하고 실제 API 전환은 자동 목 로그인을 끈다', async () => {
    vi.stubEnv('VITE_DEV_USER_ID', '')
    const auth = useAuthStore()
    await auth.enterDeveloperMode()
    await mockRequest('/leases/1', { method: 'DELETE' })
    expect((await mockRequest('/leases')).items).toHaveLength(0)
    await auth.enterDeveloperMode({ reset: true })
    expect((await mockRequest('/leases')).items).toHaveLength(1)
    await auth.leaveDeveloperMode()
    expect(developerMockMode.value).toBe(false)
    expect(localStorage.getItem('housing-dev-real-api-v1')).toBe('on')
    expect(auth.status).toBe('anonymous')
  })
  it('실제 API 전환은 로컬 개발 사용자로 프로필을 읽고 인증 상태를 유지한다', async () => {
    vi.stubEnv('VITE_DEV_USER_ID', '1')
    const auth = useAuthStore()
    configureHttpAuth(auth)
    await auth.enterDeveloperMode()
    const profile = { userId: 1, nickname: 'Local Dev' }
    fetch.mockResolvedValueOnce({
      ok: true,
      status: 200,
      json: async () => ({ data: profile }),
    })

    await auth.leaveDeveloperMode()

    expect(developerMockMode.value).toBe(false)
    expect(localStorage.getItem('housing-dev-real-api-v1')).toBe('on')
    expect(auth.status).toBe('authenticated')
    expect(auth.user).toEqual(profile)
    expect(auth.devUserId).toBe(1)
    const [, options] = fetch.mock.calls.at(-1)
    expect(new Headers(options.headers).get('X-Dev-User-Id')).toBe('1')
  })
  it('실제 API 개발 모드는 새로고침 후에도 로컬 사용자로 복원한다', async () => {
    vi.stubEnv('VITE_DEV_USER_ID', '1')
    vi.stubEnv('VITE_LOCAL_API', 'true')
    setDeveloperMockMode(false)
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
  it('중복 저장은 같은 목 요청 키에 같은 결과를 반환한다', async () => {
    const options = {
      method: 'POST',
      json: { amount: 1000000, paidOn: '2026-12-21' },
      headers: { 'Idempotency-Key': 'test' },
    }
    const first = await mockRequest('/leases/1/refunds', options)
    const second = await mockRequest('/leases/1/refunds', options)
    expect(second.refundId).toBe(first.refundId)
    expect((await mockRequest('/leases/1')).refunds).toHaveLength(2)
  })
})

it('로컬 화면에 발표 링크와 카카오 로그인만 표시한다', async () => {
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
    const tools = mount(DeveloperTools)
    expect(tools.text()).toBe('3분용 발표자료')
    expect(tools.get('a').attributes('href')).toBe('/presentation.html')
    tools.unmount()
  } finally {
    wrapper.unmount()
  }
})

it('기존 개발 사용자 설정이 있어도 기본 로그인은 쿠키 세션으로 복원한다', async () => {
  setDeveloperMockMode(false)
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
