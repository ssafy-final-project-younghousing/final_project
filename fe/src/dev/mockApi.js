// Loaded only by Vite development builds. Mock writes never reach the backend.
import { cellToLatLng } from 'h3-js'
import { presenting, setDeveloperMockMode } from './session.js'

const key = 'housing-dev-mock-data-v1'
const now = () => new Date().toISOString()
const date = (offset = 0) => {
  const d = new Date()
  d.setUTCDate(d.getUTCDate() + offset)
  return d.toISOString().slice(0, 10)
}
const clone = (value) => structuredClone(value)
const error = (status, message) =>
  Object.assign(new Error(message), { status, code: 'DEV_MOCK_ERROR' })
const page = (items) => ({
  items,
  page: 0,
  size: 20,
  total: items.length,
  totalElements: items.length,
  hasNext: false,
})
let memory
function fresh() {
  const home = {
    homeCardId: 1,
    cardLabel: '신림동 개발 샘플 집',
    addressText: '서울특별시 관악구 신림동',
    propertyType: 'MULTI_FAMILY',
    leaseType: 'JEONSE',
    areaM2: 33,
    depositManwon: 4800,
    monthlyRentManwon: 0,
    maintenanceFeeManwon: 5,
    bjdCode: '1162010200',
    sggCode: '11620',
    bjdongCode: '10200',
    umdName: '신림동',
    deleted: false,
    createdAt: now(),
    updatedAt: now(),
  }
  const terms = {
    leaseVersionId: 1,
    versionNo: 1,
    startDate: date(-365),
    endDate: date(30),
    deposit: 48000000,
    monthlyRent: 0,
  }
  return {
    signedIn: true,
    user: {
      userId: 900000001,
      nickname: '브라우저 개발 사용자',
      provider: 'DEV_MOCK',
      profileImageUrl: null,
    },
    homes: [home],
    leases: [
      {
        leaseId: 1,
        revision: 0,
        homeCardId: 1,
        currentTerms: terms,
        versions: [terms],
        checks: ['MOVE_IN_REPORT', 'FIXED_DATE'].map((checkType) => ({
          checkType,
          confirmedDate: date(-364),
        })),
        refunds: [{ refundId: 1, paidOn: date(-1), amount: 40000000 }],
        createdAt: now(),
      },
    ],
    cases: [
      {
        caseId: 1,
        leaseId: 1,
        revision: 0,
        moveOutDate: terms.endDate,
        answers: {
          BUILDING_STATUS: 'NORMAL',
          SENIOR_RIGHTS: 'NONE',
          DEPOSIT_INSURANCE: 'NOT_JOINED',
        },
        status: 'COMPLETED',
        analysis: null,
        failure: null,
        createdAt: now(),
        updatedAt: now(),
      },
    ],
    nextId: 10,
    requestKeys: {},
  }
}
function state() {
  if (memory) return memory
  if (presenting) {
    memory = fresh()
    analyze(memory.cases[0])
    return memory
  }
  try {
    memory = JSON.parse(localStorage.getItem(key))
  } catch {
    /* Recover corrupt local fixtures. */
  }
  if (!memory?.homes || !memory?.leases || !memory?.user) memory = fresh()
  return memory
}
function persist() {
  if (presenting) return
  localStorage.setItem(key, JSON.stringify(state()))
}
export function activateMockMode({ reset = false } = {}) {
  if (!import.meta.env.DEV) throw error(404, '개발 환경에서만 사용할 수 있어요.')
  if (reset) memory = fresh()
  state().signedIn = true
  if (state().cases[0] && !state().cases[0].analysis) analyze(state().cases[0])
  persist()
  setDeveloperMockMode(true)
  return clone(state().user)
}
export function mockSession() {
  return state().signedIn ? clone(state().user) : null
}
export function signOutMock() {
  state().signedIn = false
  persist()
}
function home(id) {
  const found = state().homes.find((item) => item.homeCardId === Number(id))
  if (!found) throw error(404, '집 카드를 찾을 수 없어요.')
  return found
}
function lease(id) {
  const found = state().leases.find((item) => item.leaseId === Number(id))
  if (!found) throw error(404, '계약을 찾을 수 없어요.')
  return found
}
function leaseView(item) {
  const totalRefunded = item.refunds.reduce((sum, refund) => sum + refund.amount, 0)
  return {
    ...item,
    homeCard: state().homes.find((h) => h.homeCardId === item.homeCardId) || { deleted: true },
    totalRefunded,
    remaining: item.currentTerms.deposit - totalRefunded,
  }
}
function caseRow(id) {
  const found = state().cases.find((item) => item.caseId === Number(id))
  if (!found) throw error(404, '상담을 찾을 수 없어요.')
  lease(found.leaseId)
  return found
}
const fields = {
  BUILDING_STATUS: [
    '건물 상태',
    ['NORMAL', '주거용·위반 없음'],
    ['VIOLATION', '위반건축물'],
    ['NON_RESIDENTIAL', '주거용 아닌 용도'],
    ['NO_MOVE_IN', '전입신고 불가'],
  ],
  SENIOR_RIGHTS: ['등기상 선순위 권리', ['NONE', '없어요'], ['EXISTS', '있어요']],
  DEPOSIT_INSURANCE: ['보증 가입', ['JOINED', '가입했어요'], ['NOT_JOINED', '미가입']],
}
function caseView(item) {
  const current = leaseView(lease(item.leaseId))
  const missing = Object.keys(fields).filter((key) => !item.answers[key])
  const next = missing[0]
  const facts = [
    ['DEPOSIT', '보증금', String(current.currentTerms.deposit)],
    ['REMAINING', '미반환액', String(current.remaining)],
    ['MOVE_OUT_DATE', '퇴거일', item.moveOutDate],
    ...Object.entries(item.answers).map(([key, value]) => [key, fields[key]?.[0] || key, value]),
    ...current.checks.map((check) => [
      check.checkType === 'FIXED_DATE' ? 'FIXED_DATE' : 'MOVE_IN_REPORT_DATE',
      check.checkType === 'FIXED_DATE' ? '확정일자' : '전입신고일',
      check.confirmedDate,
    ]),
  ].map(([key, label, value]) => ({
    key,
    label,
    value: value === 'UNKNOWN' ? null : value,
    state: value === 'UNKNOWN' ? 'UNKNOWN' : value ? 'KNOWN' : 'MISSING',
    source: ['DEPOSIT', 'REMAINING'].includes(key) ? 'LEASE' : 'USER',
  }))
  return {
    ...item,
    facts,
    pendingQuestionCount: missing.length,
    question:
      item.status === 'NEEDS_INFO' && next
        ? {
            questionId: next,
            text: fields[next][0] + '를 확인해 주세요.',
            answerType: 'CHOICE',
            options: fields[next].slice(1).map(([value, label]) => ({ value, label })),
            allowUnknown: true,
            evidenceDocument: next === 'BUILDING_STATUS' ? '건축물대장' : '계약 관련 서류',
          }
        : null,
  }
}
function analyze(item) {
  const current = leaseView(lease(item.leaseId))
  item.status = 'COMPLETED'
  item.failure = null
  item.analysis = {
    analysisId: state().nextId++,
    caseRevision: item.revision,
    leaseVersionId: current.currentTerms.leaseVersionId,
    createdAt: now(),
    modelVersion: 'dev-mock',
    citations: [
      {
        citationId: 1,
        chunkId: 1,
        sourceType: 'GUIDE',
        title: '개발 화면 확인용 안내',
        locator: '',
        sourceVersion: 'mock',
        sourceUrl: 'https://www.law.go.kr',
        quotedText: '화면 확인용 샘플이며 실제 법률 분석 결과가 아닙니다.',
      },
    ],
    result: {
      judgement: 'NEEDS_MORE_INFO',
      summary: '개발 목 데이터예요. 실제 계약 판단 없이 결과 화면의 배치와 이동을 확인하세요.',
      remaining: current.remaining,
      usedFactKeys: ['DEPOSIT', 'REMAINING', 'BUILDING_STATUS'],
      conditions: [
        {
          description: '계약 관련 서류 확인',
          status: 'UNKNOWN',
          factKeys: ['BUILDING_STATUS'],
          citationIds: [1],
        },
      ],
      procedures: [
        {
          order: 1,
          title: '서류 확인',
          description: '목 화면에서 안내와 준비 서류 배치를 확인해요.',
          documents: ['임대차계약서', '등기사항증명서'],
          citationIds: [1],
        },
      ],
      pendingChecks: [
        { description: '실제 정보는 API 모드에서 확인하세요.', evidenceDocument: '공식 원문' },
      ],
      precedentComparisons: [],
      disclaimer: '개발 전용 목 결과입니다. 실제 AI·법률 상담을 호출하지 않았습니다.',
    },
  }
}
function route(path, options) {
  const url = new URL(path, 'http://development.invalid')
  const p = url.pathname,
    method = options.method || 'GET',
    body = options.json || {}
  const db = state()
  if (p === '/auth/logout') {
    signOutMock()
    return
  }
  if (!db.signedIn) throw error(401, '개발자 모드로 다시 로그인해 주세요.')
  if (p === '/users/me') {
    if (method === 'PATCH') db.user.nickname = body.nickname
    if (method === 'DELETE') {
      signOutMock()
      return
    }
    return db.user
  }
  if (p === '/home-cards') {
    if (method === 'POST') {
      const card = {
        ...body,
        homeCardId: db.nextId++,
        createdAt: now(),
        updatedAt: now(),
        deleted: false,
      }
      db.homes.push(card)
      return { card }
    }
    return page(db.homes)
  }
  if (/^\/home-cards\/\d+\/comparison$/.test(p)) {
    return { status: 'INSUFFICIENT_SAMPLE', summary: null, sampleCount: 0, transactions: [] }
  }
  let match = p.match(/^\/home-cards\/(\d+)$/)
  if (match) {
    const card = home(match[1])
    if (method === 'DELETE') {
      db.homes = db.homes.filter((h) => h !== card)
      return
    }
    if (method === 'PATCH') Object.assign(card, body, { updatedAt: now() })
    return { card, latestExpenseSummary: null, latestComparison: null }
  }
  if (p === '/leases' && method === 'POST') {
    home(body.homeCardId)
    const terms = { ...body, leaseVersionId: db.nextId++, versionNo: 1 }
    const item = {
      leaseId: db.nextId++,
      revision: 0,
      homeCardId: Number(body.homeCardId),
      currentTerms: terms,
      versions: [terms],
      checks: [],
      refunds: [],
      createdAt: now(),
    }
    db.leases.push(item)
    return { ...terms, leaseId: item.leaseId, revision: 0 }
  }
  if (p === '/leases') return { items: db.leases.map(leaseView) }
  match = p.match(/^\/homes\/(\d+)\/leases$/)
  if (match)
    return { items: db.leases.filter((l) => l.homeCardId === Number(match[1])).map(leaseView) }
  match = p.match(/^\/leases\/(\d+)(?:\/(versions|checks|refunds|consultations)(?:\/([^/]+))?)?$/)
  if (match) {
    const item = lease(match[1]),
      area = match[2],
      id = match[3]
    if (!area) {
      if (method === 'DELETE') {
        db.leases = db.leases.filter((l) => l !== item)
        return
      }
      if (method === 'PATCH') {
        if (body.revision !== item.revision)
          throw error(409, '다른 화면에서 계약이 바뀌었어요. 다시 불러오세요.')
        Object.assign(item.currentTerms, body)
        item.revision++
      }
      return leaseView(item)
    }
    if (area === 'checks') {
      const check = { checkType: id, confirmedDate: body.confirmedDate }
      item.checks = item.checks.filter((c) => c.checkType !== id).concat(check)
      item.revision++
      return check
    }
    if (area === 'versions') {
      if (body.revision !== item.revision) throw error(409, '계약을 다시 불러오세요.')
      const terms = {
        ...body,
        leaseVersionId: db.nextId++,
        versionNo: item.currentTerms.versionNo + 1,
      }
      item.currentTerms = terms
      item.versions.push(terms)
      item.revision++
      return { ...terms, leaseId: item.leaseId, revision: item.revision }
    }
    if (area === 'refunds') {
      if (method === 'DELETE') {
        item.refunds = item.refunds.filter((r) => r.refundId !== Number(id))
        return
      }
      if (!(body.amount > 0) || body.amount > leaseView(item).remaining)
        throw error(400, '남은 보증금 범위로 입력하세요.')
      const refund = { refundId: db.nextId++, ...body }
      item.refunds.push(refund)
      return { ...refund, ...leaseView(item) }
    }
    if (area === 'consultations') {
      if (method === 'GET')
        return { items: db.cases.filter((c) => c.leaseId === item.leaseId).toReversed() }
      const current = {
        caseId: db.nextId++,
        leaseId: item.leaseId,
        revision: 0,
        moveOutDate: body.moveOutDate,
        answers: {},
        analysis: null,
        failure: null,
        status: 'NEEDS_INFO',
        createdAt: now(),
        updatedAt: now(),
      }
      if (body.seniorRights) current.answers.SENIOR_RIGHTS = body.seniorRights
      if (body.depositInsurance) current.answers.DEPOSIT_INSURANCE = body.depositInsurance
      db.cases.push(current)
      return caseView(current)
    }
  }
  match = p.match(/^\/consultations\/(\d+)(?:\/(answers|analyses|facts|messages))?$/)
  if (match) {
    const item = caseRow(match[1]),
      area = match[2]
    if (area === 'facts') {
      if (body.revision !== item.revision) throw error(409, '상담 정보를 다시 불러오세요.')
      item.moveOutDate = body.moveOutDate
      item.answers = {}
      if (body.seniorRights) item.answers.SENIOR_RIGHTS = body.seniorRights
      if (body.depositInsurance) item.answers.DEPOSIT_INSURANCE = body.depositInsurance
      item.revision++
      item.status = 'NEEDS_INFO'
    }
    if (area === 'answers') {
      item.answers[body.questionId] = body.unknown ? 'UNKNOWN' : body.value
      item.revision++
      if (!caseView(item).question) analyze(item)
    }
    if (area === 'analyses') analyze(item)
    if (area === 'messages') {
      const context = `${item.revision}:${lease(item.leaseId).revision}`
      item.messages ||= []
      if (method === 'GET') {
        const before = Number(new URL(path, 'http://mock').searchParams.get('beforeId')) || Infinity
        const size = Math.min(
          50,
          Number(new URL(path, 'http://mock').searchParams.get('size')) || 20,
        )
        const all = item.messages.filter(
          (entry) => entry.contextVersion === context && entry.exchangeId < before,
        )
        const items = all.slice(-size)
        return {
          items,
          hasMore: all.length > size,
          nextBeforeId: all.length > size ? items[0].exchangeId : null,
          contextVersion: context,
        }
      }
      const reply = {
        answer:
          '개발 목 답변이에요. 실제 AI 호출 없이 대화 말풍선·추천 질문·입력창 배치를 확인할 수 있어요.',
        citations: [],
        modelVersion: 'dev-mock',
        status: 'ANSWERED',
        exchangeId: item.messages.length + 1,
        contextVersion: context,
      }
      item.messages.push({ ...reply, question: body.question, createdAt: now() })
      return reply
    }
    return caseView(item)
  }
  if (p === '/map/hex-clusters') {
    const params = url.searchParams
    const resolution = Number(params.get('resolution') || 8)
    const propertyType = params.get('propertyType') || 'ALL'
    const leaseType = params.get('leaseType') || 'MONTHLY_RENT'
    const months = Number(params.get('months') || 12)
    const budgetRaw = params.get('maxMonthlyBudgetManwon')
    const maxMonthlyBudgetManwon = budgetRaw !== null && budgetRaw !== '' ? Number(budgetRaw) : null
    const cells = (params.get('cells') || '')
      .split(',')
      .map((s) => s.trim())
      .filter(Boolean)
    const sampleDongs = ['태평동', '유천동', '오류동', '용두동', '문화동', '대흥동', '선화동']
    const items = cells.map((hexId, idx) => {
      const [lat, lng] = cellToLatLng(hexId)
      const seed = parseInt(hexId.slice(-4), 16) || idx * 17
      const medianRent = 34 + (seed % 42)
      const medianDeposit = 2500 + (seed % 8) * 500
      const jeonseDeposit = 9500 + (seed % 9) * 1500
      const txCount = 8 + (seed % 34)
      const wolse = { txCount: Math.max(4, Math.floor(txCount * 0.65)), medianDepositManwon: medianDeposit, medianRentManwon: medianRent }
      const jeonse = { txCount: Math.max(2, txCount - wolse.txCount), medianDepositManwon: jeonseDeposit, medianRentManwon: 0 }
      const withinBudget =
        maxMonthlyBudgetManwon == null || leaseType === 'JEONSE'
          ? null
          : medianRent <= maxMonthlyBudgetManwon
      return {
        hexId,
        resolution,
        centerLat: Number(lat.toFixed(7)),
        centerLng: Number(lng.toFixed(7)),
        txCount,
        medianDepositManwon: leaseType === 'JEONSE' ? jeonseDeposit : leaseType === 'ALL' ? null : medianDeposit,
        medianRentManwon: leaseType === 'JEONSE' ? 0 : leaseType === 'ALL' ? null : medianRent,
        p25RentManwon: Math.max(25, medianRent - 8),
        p75RentManwon: medianRent + 10,
        wolseSummary: wolse,
        jeonseSummary: jeonse,
        dongs: [
          {
            bjdCode: '3014011200',
            sggCode: '30140',
            umdName: sampleDongs[seed % sampleDongs.length],
            txCount,
          },
        ],
        sampleStatus: txCount >= 5 ? 'NORMAL' : 'INSUFFICIENT',
        withinBudget,
      }
    })
    return {
      resolution,
      propertyType,
      leaseType,
      months,
      maxMonthlyBudgetManwon,
      items,
      diagnostics: {
        requestedCells: cells.length,
        l1HitCells: 0,
        l2HitCells: cells.length,
        computedCells: 0,
        dbQueries: 0,
        estimatedLegacyQueries: cells.length * (propertyType === 'ALL' ? 4 : 1) * months,
        elapsedMs: 2,
        cacheTier: 'DEV_MOCK',
        singleFlightShared: false,
        dataVersion: 'mock-v1',
        etag: `W/"mock-${resolution}-${cells.length}"`,
      },
    }
  }
  if (p === '/policies/bookmarks') return page([])
  if (p === '/housing-profile') return { conditions: null }
  // Unsupported mock requests must never fall through to a real server.
  throw error(404, '이 요청은 개발 목 데이터에 없어요. 실제 API 모드에서 확인하세요.')
}
export async function mockRequest(path, options = {}) {
  options.signal?.throwIfAborted()
  const method = options.method || 'GET'
  const requestKey = new Headers(options.headers).get('Idempotency-Key')
  const cacheKey = requestKey && `${method}:${path}:${requestKey}`
  const input = JSON.stringify(options.json || {})
  if (cacheKey && state().requestKeys[cacheKey]) {
    const cached = state().requestKeys[cacheKey]
    if (cached.input !== input) throw error(409, '같은 요청 키의 입력이 달라졌어요.')
    return clone(cached.result)
  }
  const result = route(path, options)
  if (cacheKey) state().requestKeys[cacheKey] = { input, result: clone(result) }
  persist()
  return clone(result)
}
