import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { flushPromises, mount } from '@vue/test-utils'
import { createPinia, setActivePinia } from 'pinia'
import { createMemoryHistory, createRouter, RouterView } from 'vue-router'
import productionRouter from '../router/index.js'
import { useAuthStore } from '../stores/auth.js'
import { getHome } from '../api/housing.js'
import { createLease, getLease, listLeases, saveLeaseCheck, updateLease } from '../api/leases.js'
import {
  answerConsultation,
  getConsultation,
  listConsultations,
  listConsultationMessages,
  saveConsultationFacts,
  sendConsultationMessage,
  startConsultation,
} from '../api/consultations.js'

vi.mock('../api/housing.js', () => ({
  getHome: vi.fn(),
  listHomes: vi.fn().mockResolvedValue({ items: [], total: 0 }),
  deleteHome: vi.fn(),
}))
vi.mock('../api/leases.js', () => ({
  getLease: vi.fn(),
  listLeases: vi.fn(),
  createLease: vi.fn(),
  updateLease: vi.fn(),
  renewLease: vi.fn(),
  deleteLease: vi.fn(),
  saveLeaseCheck: vi.fn(),
}))
vi.mock('../api/consultations.js', () => ({
  getConsultation: vi.fn(),
  listConsultations: vi.fn(),
  saveConsultationFacts: vi.fn(),
  sendConsultationMessage: vi.fn(),
  listConsultationMessages: vi
    .fn()
    .mockResolvedValue({ items: [], hasMore: false, nextBeforeId: null }),
  startConsultation: vi.fn(),
  answerConsultation: vi.fn(),
  reanalyzeConsultation: vi.fn(),
}))
vi.mock('../api/support.js', () => ({
  listPolicyBookmarks: vi.fn().mockResolvedValue({ items: [], total: 0 }),
}))

const lease = {
  leaseId: 42,
  revision: 3,
  homeCard: {
    homeCardId: 6,
    cardLabel: '신림동 전셋집',
    addressText: '서울 관악구',
    deleted: false,
  },
  currentTerms: {
    leaseVersionId: 1,
    versionNo: 1,
    startDate: '2025-01-01',
    endDate: '2026-12-31',
    deposit: 48000000,
    monthlyRent: 0,
  },
  totalRefunded: 40000000,
  remaining: 8000000,
  versions: [],
  refunds: [],
  checks: [
    { checkType: 'MOVE_IN_REPORT', confirmedDate: '2025-01-02' },
    { checkType: 'FIXED_DATE', confirmedDate: '2025-01-02' },
  ],
}
const consultation = {
  caseId: 8,
  leaseId: 42,
  revision: 7,
  status: 'NEEDS_INFO',
  analysis: null,
  facts: [
    { key: 'MOVE_OUT_DATE', value: '2026-12-31', state: 'KNOWN' },
    { key: 'SENIOR_RIGHTS', state: 'UNKNOWN' },
    { key: 'DEPOSIT_INSURANCE', value: 'JOINED', state: 'KNOWN' },
  ],
  question: {
    text: '선순위 권리를 확인하셨나요?',
    questionId: 'SENIOR_RIGHTS',
    answerType: 'CHOICE',
    options: [{ value: 'NONE', label: '없어요' }],
    allowUnknown: true,
  },
  pendingQuestionCount: 1,
}
let wrapper, router
async function open(path) {
  const pinia = createPinia()
  setActivePinia(pinia)
  const auth = useAuthStore()
  auth.user = { userId: 1, nickname: '개발 사용자' }
  auth.status = 'authenticated'
  router = createRouter({ history: createMemoryHistory(), routes: productionRouter.options.routes })
  await router.push(path)
  await router.isReady()
  wrapper = mount(RouterView, { global: { plugins: [pinia, router] } })
  await flushPromises()
  return wrapper
}
beforeEach(() => {
  vi.clearAllMocks()
  getHome.mockResolvedValue({
    card: { homeCardId: 6, cardLabel: '신림동 전셋집', depositManwon: 4800, monthlyRentManwon: 0 },
  })
  getLease.mockResolvedValue(structuredClone(lease))
  listLeases.mockResolvedValue([structuredClone(lease)])
  createLease.mockResolvedValue({ leaseId: 42 })
  saveLeaseCheck.mockResolvedValue({})
  listConsultations.mockResolvedValue([
    { caseId: 8, status: 'NEEDS_INFO', createdAt: '2026-12-21T01:00:00Z' },
  ])
  getConsultation.mockResolvedValue(structuredClone(consultation))
  saveConsultationFacts.mockResolvedValue({ ...structuredClone(consultation), revision: 8 })
  HTMLDialogElement.prototype.showModal = function () {
    this.setAttribute('open', '')
  }
  HTMLDialogElement.prototype.close = function () {
    this.removeAttribute('open')
  }
})
afterEach(() => {
  wrapper?.unmount()
  wrapper = undefined
  vi.useRealTimers()
})

describe('Feat3 actual screen flows', () => {
  it('집 카드 번호를 묻지 않고 선택한 집 금액을 불러와 계약을 저장한다', async () => {
    await open('/leases/new?homeCardId=6')
    expect(wrapper.text()).toContain('신림동 전셋집')
    expect(wrapper.text()).not.toContain('집 카드 번호')
    expect(wrapper.findAll('input')).toHaveLength(4)
    expect(wrapper.get('input[type="number"]').element.value).toBe('48000000')
    await wrapper.get('form').trigger('submit')
    expect(wrapper.text()).toContain('계약서에 적힌 날짜')
    expect(createLease).not.toHaveBeenCalled()
    const dates = wrapper.findAll('input[type="date"]')
    await dates[0].setValue('2025-01-01')
    await dates[1].setValue('2026-12-31')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(createLease).toHaveBeenCalledWith(
      expect.objectContaining({ homeCardId: 6, deposit: 48000000 }),
      expect.any(String),
    )
    await vi.waitFor(() => expect(router.currentRoute.value.name).toBe('lease-detail'))
  })
  it('저장 전 이탈은 계속 수정 또는 변경 버리기를 선택해야 한다', async () => {
    await open('/leases/42/edit')
    await wrapper.findAll('input[type="number"]')[0].setValue('49000000')
    const navigation = router.push('/leases')
    await flushPromises()
    expect(wrapper.find('dialog[open]').text()).toContain('수정한 내용을 저장하지 않을까요?')
    const keep = wrapper.findAll('dialog button').find((button) => button.text() === '계속 수정')
    await keep.trigger('click')
    await navigation
    expect(router.currentRoute.value.name).toBe('lease-edit')
    expect(wrapper.findAll('input[type="number"]')[0].element.value).toBe('49000000')
  })
  it('입주 체크 서류 안내가 있으며 바뀐 날짜만 저장하고 조회로 돌아간다', async () => {
    await open('/leases/42/checks/edit')
    expect(wrapper.text()).toContain('계약 전 서류 확인')
    await wrapper.findAll('input[type="date"]')[0].setValue('2025-01-03')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(saveLeaseCheck).toHaveBeenCalledTimes(1)
    expect(saveLeaseCheck).toHaveBeenCalledWith(42, 'MOVE_IN_REPORT', '2025-01-03')
    expect(router.currentRoute.value.name).toBe('lease-checks')
  })
  it('저장된 확인일을 빈 값으로 지우면 저장하지 않고 안내한다', async () => {
    await open('/leases/42/checks/edit')
    await wrapper.findAll('input[type="date"]')[0].setValue('')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(saveLeaseCheck).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('저장된 날짜는 삭제할 수 없어요')
  })
  it('409 이후 최신 값을 읽어도 사용자가 바꾼 필드만 유지한다', async () => {
    updateLease.mockRejectedValue(
      Object.assign(new Error('다른 곳에서 먼저 수정됐어요'), { code: 'LEASE_REVISION_CONFLICT' }),
    )
    await open('/leases/42/edit')
    await wrapper.findAll('input[type="number"]')[0].setValue('49000000')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    getLease.mockResolvedValue({
      ...structuredClone(lease),
      revision: 4,
      currentTerms: { ...lease.currentTerms, monthlyRent: 30000 },
    })
    await wrapper
      .findAll('button')
      .find((button) => button.text() === '최신 내용 불러오기')
      .trigger('click')
    await flushPromises()
    expect(wrapper.findAll('input[type="number"]').map((input) => input.element.value)).toEqual([
      '49000000',
      '30000',
    ])
  })
  it('다른 계정의 계약은 수정 폼 대신 접근 불가를 보여준다', async () => {
    getLease.mockRejectedValue(
      Object.assign(new Error('없음'), { status: 404, code: 'LEASE_NOT_FOUND' }),
    )
    await open('/leases/999/edit')
    expect(wrapper.text()).toContain('계약을 확인할 수 없어요')
    expect(wrapper.find('form').exists()).toBe(false)
  })
})
describe('Feat4 saved facts and follow-up chat', () => {
  it('이어 상담에서 현재 분석의 추가 확인 사항과 맞춤 절차를 보여준다', async () => {
    getConsultation.mockResolvedValue({
      ...consultation,
      status: 'COMPLETED',
      question: null,
      analysis: {
        caseRevision: 7,
        leaseVersionId: 1,
        result: {
          remaining: lease.remaining,
          pendingChecks: [{ description: '퇴거일 확인', evidenceDocument: '초본' }],
          procedures: [{ title: '반환 요청' }],
        },
      },
    })
    await open('/consultations/8/chat')
    expect(wrapper.get('.chat-message').text()).toContain('퇴거일 확인')
    expect(wrapper.get('.chat-message').text()).toContain('초본')
    expect(wrapper.get('.suggested-questions').text()).toContain('반환 요청')
  })
  it('프로필 상담 정보 저장은 revision을 보내고 새 상담을 만들지 않는다', async () => {
    await open('/leases/42/consultation-info')
    await wrapper.find('input[type="date"]').setValue('2026-12-25')
    await wrapper.get('form').trigger('submit')
    expect(wrapper.get('select').element.value).toBe('UNKNOWN')
    await wrapper.get('form').trigger('submit')
    expect(wrapper.get('select').element.value).toBe('JOINED')
    expect(saveConsultationFacts).not.toHaveBeenCalled()
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(saveConsultationFacts).toHaveBeenCalledWith(8, {
      revision: 7,
      moveOutDate: '2026-12-25',
      seniorRights: 'UNKNOWN',
      depositInsurance: 'JOINED',
    })
    expect(startConsultation).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('상담 정보를 저장했어요')
  })
  it('입력과 보내기는 같은 폼에 있고 서버 응답과 원문 링크를 표시한다', async () => {
    sendConsultationMessage.mockResolvedValue({
      answer: '등기사항증명서를 확인하세요.',
      citations: [
        {
          citationId: 3,
          title: '법령',
          quotedText: '확인된 원문 인용',
          sourceUrl: 'https://www.law.go.kr',
        },
      ],
    })
    await open('/consultations/8/chat')
    const form = wrapper.find('form.chat-input')
    expect(form.find('textarea').exists()).toBe(true)
    expect(form.find('button[type="submit"]').exists()).toBe(true)
    await form.find('textarea').setValue('준비 서류가 궁금해요')
    await form.trigger('submit')
    await flushPromises()
    expect(sendConsultationMessage).toHaveBeenCalledWith(
      8,
      '준비 서류가 궁금해요',
      expect.any(AbortSignal),
      expect.any(Array),
      expect.any(String),
    )
    expect(wrapper.text()).toContain('등기사항증명서를 확인하세요.')
    expect(wrapper.find('a[href="https://www.law.go.kr"]').exists()).toBe(true)
  })
  it('서버 대화를 복원하고 이전 대화를 커서로 추가한다', async () => {
    listConsultationMessages
      .mockResolvedValueOnce({
        items: [{ exchangeId: 12, question: '저장한 질문', answer: '저장한 답변', citations: [] }],
        hasMore: true,
        nextBeforeId: 12,
      })
      .mockResolvedValueOnce({
        items: [{ exchangeId: 11, question: '이전 질문', answer: '이전 답변', citations: [] }],
        hasMore: false,
        nextBeforeId: null,
      })
    await open('/consultations/8/chat')
    expect(wrapper.text()).toContain('저장한 답변')
    await wrapper
      .findAll('button')
      .find((item) => item.text() === '이전 대화 보기')
      .trigger('click')
    await flushPromises()
    expect(listConsultationMessages).toHaveBeenLastCalledWith(
      8,
      { beforeId: 12 },
      expect.any(AbortSignal),
    )
    expect(wrapper.findAll('.chat-message.user').map((item) => item.text())).toEqual([
      '이전 질문',
      '저장한 질문',
    ])
    expect(sendConsultationMessage).not.toHaveBeenCalled()
  })
  it('상담 사실이 바뀐 충돌은 재전송 대신 최신 상담을 불러온다', async () => {
    sendConsultationMessage.mockRejectedValueOnce(
      Object.assign(new Error('상담 정보가 변경되었어요.'), { status: 409 }),
    )
    await open('/consultations/8/chat')
    await wrapper.find('textarea').setValue('준비 서류를 알려주세요')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    const action = wrapper.find('[role="alert"] button')
    expect(action.text()).toBe('최신 상담 불러오기')
    await action.trigger('click')
    await flushPromises()
    expect(sendConsultationMessage).toHaveBeenCalledTimes(1)
    expect(wrapper.find('[role="alert"]').exists()).toBe(false)
    expect(wrapper.findAll('.chat-message.user')).toHaveLength(0)
  })
  it('한글 조합과 Shift+Enter는 보내지 않고 Enter만 전송한다', async () => {
    sendConsultationMessage.mockResolvedValue({ answer: '확인한 답변', citations: [] })
    await open('/consultations/8/chat')
    const field = wrapper.find('textarea')
    await field.setValue('준비 서류를 알려주세요')
    await field.trigger('keydown', { key: 'Enter', isComposing: true })
    await field.trigger('keydown', { key: 'Enter', shiftKey: true })
    expect(sendConsultationMessage).not.toHaveBeenCalled()
    await field.trigger('keydown', { key: 'Enter' })
    await flushPromises()
    expect(sendConsultationMessage).toHaveBeenCalledTimes(1)
  })
  it('모델 장애를 가짜 답변으로 바꾸지 않고 같은 질문을 재전송한다', async () => {
    sendConsultationMessage
      .mockRejectedValueOnce(new Error('모델 서버 연결을 확인해 주세요.'))
      .mockResolvedValueOnce({ answer: '확인된 답변', citations: [] })
    await open('/consultations/8/chat')
    await wrapper.find('textarea').setValue('다음 행동을 알려주세요')
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[role="alert"]').text()).toContain('모델 서버 연결')
    expect(wrapper.findAll('.chat-message.assistant')).toHaveLength(1)
    await wrapper.find('[role="alert"] button').trigger('click')
    await flushPromises()
    expect(sendConsultationMessage).toHaveBeenCalledTimes(2)
    expect(sendConsultationMessage.mock.calls[1][4]).toBe(sendConsultationMessage.mock.calls[0][4])
    expect(wrapper.findAll('.chat-message.user')).toHaveLength(1)
    expect(wrapper.text()).toContain('확인된 답변')
  })
  it('다음 날짜 질문은 상담과 계약을 재조회하지 않고 바로 입력할 수 있다', async () => {
    answerConsultation.mockResolvedValue({
      ...consultation,
      question: {
        questionId: 'FIXED_DATE',
        text: '확정일자',
        answerType: 'DATE',
        allowUnknown: true,
      },
    })
    await open('/consultations/8')
    await wrapper.get('input[type="radio"]').setValue()
    await wrapper.get('form').trigger('submit')
    await flushPromises()
    expect(getConsultation).toHaveBeenCalledTimes(1)
    expect(getLease).toHaveBeenCalledTimes(1)
    const date = wrapper.get('input[type="date"]')
    expect(date.element.disabled).toBe(false)
    await date.setValue('2025-02-03')
    expect(wrapper.get('button[type="submit"]').element.disabled).toBe(false)
  })
  it('모름은 안내를 확인한 뒤에만 서버 답변으로 저장한다', async () => {
    answerConsultation.mockResolvedValue(structuredClone(consultation))
    await open('/consultations/8')
    await wrapper
      .findAll('button')
      .find((button) => button.text() === '모름')
      .trigger('click')
    expect(answerConsultation).not.toHaveBeenCalled()
    expect(wrapper.text()).toContain('모르는 정보는 확인할 수 있게 도와드려요')
    await wrapper
      .findAll('button')
      .find((button) => button.text() === '모름으로 계속')
      .trigger('click')
    await flushPromises()
    expect(answerConsultation).toHaveBeenCalledWith(
      8,
      {
        questionId: 'SENIOR_RIGHTS',
        unknown: true,
      },
      expect.any(AbortSignal),
    )
  })
  it('상담 정보 수정 후 이전 revision 분석 결과를 현재 결과로 보여주지 않는다', async () => {
    getConsultation.mockResolvedValue({
      ...consultation,
      revision: 8,
      analysis: {
        caseRevision: 7,
        result: { judgement: 'CLAIMABLE', summary: '이전 판단' },
        citations: [],
      },
    })
    await open('/consultations/8')
    expect(wrapper.text()).not.toContain('이전 판단')
    expect(wrapper.text()).toContain('상담 정보가 바뀌었어요')
  })
  it.each([
    ['CLAIMABLE', '청구할 수 있어요'],
    ['DIFFICULT', '청구가 어려워요'],
    ['NEEDS_MORE_INFO', '추가 확인이 필요해요'],
  ])('실제 판단값 %s에 맞는 결과와 대화 진입을 표시한다', async (judgement, title) => {
    getConsultation.mockResolvedValue({
      ...consultation,
      status: 'COMPLETED',
      question: null,
      analysis: {
        caseRevision: 7,
        leaseVersionId: 1,
        createdAt: '2026-12-21T01:00:00Z',
        modelVersion: 'test',
        citations: [],
        result: {
          judgement,
          summary: '현재 정보 기준 결과',
          remaining: 8000000,
          usedFactKeys: ['MOVE_OUT_DATE'],
          conditions: [],
          procedures: [],
          pendingChecks: [],
          precedentComparisons: [],
          disclaimer: '검토용 테스트 결과',
        },
      },
    })
    await open('/consultations/8')
    expect(wrapper.find('h1').text()).toBe(title)
    expect(wrapper.text()).toContain('판단에 사용한 사실')
    expect(wrapper.find('a[href="/consultations/8/chat"]').exists()).toBe(true)
  })
  it.each([
    ['ANALYZING', '계약과 근거를 함께 확인하고 있어요'],
    ['FAILED', '상담을 마치지 못했어요'],
  ])('상담 상태 %s를 결과와 구분해 표시한다', async (status, title) => {
    getConsultation.mockResolvedValue({
      ...consultation,
      status,
      question: null,
      failure: { message: '일시적인 모델 장애' },
    })
    await open('/consultations/8')
    expect(wrapper.text()).toContain(title)
    expect(wrapper.text()).not.toContain('현재 정보 기준 결과')
  })
})

describe('develop Feat3·4 API contract integration', () => {
  it('건물 상태 질문은 서버가 보내준 선택지 값으로 답변한다', async () => {
    getConsultation.mockResolvedValue({
      ...consultation,
      question: {
        questionId: 'BUILDING_STATUS',
        text: '건물 상태를 확인해 주세요',
        answerType: 'CHOICE',
        allowUnknown: true,
        options: [{ value: 'NO_MOVE_IN', label: '전입신고 불가' }],
      },
    })
    answerConsultation.mockResolvedValue({ ...consultation, status: 'ANALYZING', question: null })
    await open('/consultations/8')
    await wrapper.find('input[type="radio"]').setValue()
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(answerConsultation).toHaveBeenCalledWith(
      8,
      {
        questionId: 'BUILDING_STATUS',
        unknown: false,
        value: 'NO_MOVE_IN',
      },
      expect.any(AbortSignal),
    )
  })
  it('이전 상담에서 정보 수정으로 이동하면 최신 상담으로 바뀌지 않는다', async () => {
    getConsultation.mockResolvedValue({
      ...consultation,
      caseId: 5,
      facts: [
        ...consultation.facts,
        { key: 'BUILDING_STATUS', label: '건물 상태', state: 'KNOWN', value: 'VIOLATION' },
        {
          key: 'SENIOR_MORTGAGE_DATE',
          label: '근저당 설정일',
          state: 'KNOWN',
          value: '2024-01-10',
        },
      ],
    })
    await open('/leases/42/consultation-info?caseId=5')
    expect(getConsultation).toHaveBeenCalledWith('5', expect.any(AbortSignal))
    expect(wrapper.text()).toContain('위반건축물')
    expect(wrapper.text()).toContain('2024. 01. 10.')
  })
  it.each([
    { leaseVersionId: 99, remaining: 8000000 },
    { leaseVersionId: 1, remaining: 9000000 },
  ])('계약 갱신·반환금 변경으로 오래된 결과를 숨긴다: %j', async (snapshot) => {
    getConsultation.mockResolvedValue({
      ...consultation,
      status: 'COMPLETED',
      question: null,
      analysis: {
        caseRevision: 7,
        leaseVersionId: snapshot.leaseVersionId,
        citations: [],
        result: { remaining: snapshot.remaining, summary: '현재로 오해하면 안 되는 과거 판단' },
      },
    })
    await open('/consultations/8')
    expect(wrapper.text()).not.toContain('현재로 오해하면 안 되는 과거 판단')
    expect(wrapper.text()).toContain('최신 정보로 다시 분석')
  })
  it('분석 상태 조회가 한 번 실패해도 다음 주기에 자동 복구한다', async () => {
    vi.useFakeTimers()
    getConsultation
      .mockResolvedValueOnce({ ...consultation, status: 'ANALYZING', question: null })
      .mockRejectedValueOnce(new Error('일시적 조회 장애'))
      .mockResolvedValue({
        ...consultation,
        status: 'FAILED',
        question: null,
        failure: { message: '분석을 다시 시작해 주세요' },
      })
    await open('/consultations/8')
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    expect(wrapper.text()).toContain('일시적 조회 장애')
    await vi.advanceTimersByTimeAsync(2000)
    await flushPromises()
    expect(wrapper.text()).toContain('분석을 다시 시작해 주세요')
    expect(wrapper.text()).not.toContain('일시적 조회 장애')
  })
})
