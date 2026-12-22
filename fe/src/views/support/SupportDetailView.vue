<script setup>
import LoadingSkeleton from '../../components/common/LoadingSkeleton.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, ref, watch, onScopeDispose } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth.js'
import { useHousingStore } from '../../stores/housing.js'
import {
  getPolicy,
  getNotice,
  askSupport,
  getPolicyBookmark,
  savePolicyBookmark,
  removePolicyBookmark,
} from '../../api/support.js'
import { useResource } from '../../composables/useResource.js'
import { createRequestKeys } from '../../api/requestKeys.js'
import { safeExternalUrl, won } from '../../utils/housing.js'
import ResourceState from '../../components/common/ResourceState.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import JourneyStepper from '../../components/housing/JourneyStepper.vue'
import AiAdvisorAvatar from '../../components/housing/AiAdvisorAvatar.vue'
import AiSupportDrawer from '../../components/housing/AiSupportDrawer.vue'
const route = useRoute(),
  router = useRouter(),
  store = useHousingStore(),
  auth = useAuthStore(),
  isNotice = computed(() => Boolean(route.params.noticeId)),
  applying = computed(() => route.name === 'policy-apply'),
  id = computed(() => route.params.noticeId || route.params.policyId)
const data = useResource(
  (key, signal) =>
    isNotice.value ? getNotice(id.value, signal) : getPolicy(id.value, route.query.version, signal),
  () => [id.value, isNotice.value, route.query.version],
)
const source = computed(() =>
    safeExternalUrl(
      data.data.value?.detailUrl || data.data.value?.noticeUrl || data.data.value?.pcUrl,
    ),
  ),
  question = ref(''),
  answer = ref(null),
  error = ref(null),
  busy = ref(false),
  keyFor = createRequestKeys(),
  checks = ref([])
let answerController
watch(
  () => [id.value, route.query.version],
  () => {
    answerController?.abort()
    answer.value = null
    question.value = ''
    error.value = null
    busy.value = false
    checks.value = []
  },
)
onScopeDispose(() => answerController?.abort())
async function ask() {
  if (busy.value || question.value.trim().length < 2 || !data.data.value) return
  answerController = new AbortController()
  const signal = answerController.signal
  busy.value = true
  error.value = null
  try {
    const json = isNotice.value
      ? { userQuestion: question.value.trim() }
      : { userQuestion: question.value.trim(), policyVersionId: data.data.value?.policyVersionId }
    const result = await askSupport(
      isNotice.value ? 'notices' : 'policies',
      id.value,
      json,
      keyFor({ kind: isNotice.value ? 'notices' : 'policies', id: id.value, json }),
      signal,
    )
    if (!signal.aborted) answer.value = result
  } catch (e) {
    if (!signal.aborted) error.value = e
  } finally {
    if (!signal.aborted) busy.value = false
  }
}
const sourceLabels = {
  BOKJIRO_LOCAL: '복지로 지자체',
  BOKJIRO_CENTRAL: '복지로 중앙부처',
  BOKJIRO_NATIONAL: '복지로 중앙부처',
  MYHOME: '마이홈 포털',
  MYHOME_NOTICE: '마이홈 모집공고',
}
function formatSource(raw) {
  if (!raw) return ''
  return sourceLabels[raw] || raw.replace(/_/g, ' ')
}
function quickAsk(promptText) {
  question.value = promptText
  ask()
}
const docChecklist = [
  {
    id: 'resident',
    label: '주민등록등본 발급',
    desc: '최근 1개월 이내 발급본 권장',
    linkLabel: '정부24 ↗',
    url: 'https://www.gov.kr/',
  },
  {
    id: 'income',
    label: '소득금액증명원 · 건보료 납부확인서',
    desc: '중위소득 구간 확인용',
    linkLabel: '홈택스 ↗',
    url: 'https://www.hometax.go.kr/',
  },
  {
    id: 'lease',
    label: '임대차계약서 사본 (확정일자 포함)',
    desc: '임대차 거주 사실 확인용',
    linkLabel: '인터넷등기소 ↗',
    url: 'https://www.iros.go.kr/',
  },
  {
    id: 'period',
    label: '모집 기간 및 세부 자격 원문 확인',
    desc: '지자체별 예산 소진 시 조기 마감 가능',
    linkLabel: '',
    url: '',
  },
]
const allChecked = computed(() => checks.value.length === docChecklist.length)
const checkProgress = computed(() => Math.round((checks.value.length / docChecklist.length) * 100))

// 저장은 로그인 사용자 소유의 서버 데이터로만 판단한다.
const bookmark = useResource(
  (key, signal) => (key ? getPolicyBookmark(key, signal) : Promise.resolve({ saved: false })),
  () => (auth.user && !isNotice.value ? id.value : null),
)
const bookmarkBusy = ref(false),
  bookmarkError = ref(null)
const isBookmarked = computed(() => bookmark.data.value?.saved === true)
async function toggleBookmark() {
  if (!auth.user) {
    await router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  bookmarkBusy.value = true
  bookmarkError.value = null
  try {
    if (isBookmarked.value) await removePolicyBookmark(id.value)
    else await savePolicyBookmark(id.value, data.data.value?.policyVersionId)
    await bookmark.reload()
  } catch (failure) {
    bookmarkError.value = failure
  } finally {
    bookmarkBusy.value = false
  }
}

// 설문 조건 기반 AI 비서 맞춤 브리핑 요청
const assumedSupportManwon = ref(20)
const baseMonthlyWon = computed(
  () =>
    (Number(store.expense.monthlyRentManwon || 0) +
      Number(store.expense.maintenanceFeeManwon || 0)) *
    10000,
)
const simulatedMonthlyWon = computed(() =>
  Math.max(0, baseMonthlyWon.value - assumedSupportManwon.value * 10000),
)

const ageLabels = {
  UNDER_19: '19세 미만',
  AGE_19_34: '19~34세',
  AGE_35_39: '35~39세',
  AGE_40_PLUS: '40세 이상',
}
const householdLabels = {
  YOUTH_SINGLE: '청년 1인 가구',
  SINGLE: '1인 가구',
  NEWLYWED: '신혼부부',
  MULTI_CHILD: '다자녀 가구',
  GENERAL: '일반 가구',
}
const incomeLabels = {
  BELOW_50: '중위소득 50% 이하',
  BETWEEN_50_100: '중위소득 50~100%',
  BETWEEN_100_150: '중위소득 100~150%',
  ABOVE_150: '중위소득 150% 초과',
}

async function requestBriefing() {
  const parts = []
  if (store.profile.ageBand) parts.push(ageLabels[store.profile.ageBand] || store.profile.ageBand)
  if (store.profile.householdType) {
    parts.push(householdLabels[store.profile.householdType] || store.profile.householdType)
  }
  if (store.profile.regionSido || store.profile.regionSigungu) {
    parts.push([store.profile.regionSido, store.profile.regionSigungu].filter(Boolean).join(' '))
  }
  if (store.profile.incomeBand) {
    parts.push(incomeLabels[store.profile.incomeBand] || store.profile.incomeBand)
  }
  if (store.profile.isHomeless === true) parts.push('무주택')
  const condText = parts.length ? `내 조건(${parts.join(', ')}) 기준으로 ` : ''
  question.value = `${condText}이 정책의 핵심 자격 요건, 꼭 챙겨야 할 서류, 신청 방법을 원문에 근거해 간단히 브리핑해 주세요.`
  await ask()
}
const blockLabels = {
  summaryText: '정책 요약',
  targetText: '지원 대상',
  selectionText: '선정 기준',
  benefitText: '지원 내용',
  applicationText: '신청 방법',
  contactText: '담당 기관',
}
</script>
<template>
  <section class="page page-form housing-page">
    <JourneyStepper
      :steps="['조건 입력', '지원 탐색', '원문 확인', '신청 준비']"
      :current="applying ? 4 : 3"
      :reachable="applying ? 4 : 3"
      @select="$event < 3 && router.push({ name: 'policies' })"
    /><PageHeading
      :title="applying ? '신청 전에 확인하세요' : isNotice ? '모집공고 상세' : '정책 상세'"
      description="원문을 확인한 뒤 공식 신청으로 이어가세요."
      :back="{ name: isNotice ? 'notices' : 'policies' }"
    /><ResourceState :has-content="Boolean(data.data.value)" skeleton="policy-detail"
      :loading="data.loading.value"
      :error="data.error.value"
      @retry="data.reload"
    /><div class="skeleton-inline" v-skeleton="data.loading.value" v-if="data.data.value"
      ><article class="stack">
        <h2>{{ data.data.value.title }}</h2>
        <p class="muted">
          {{
            [
              formatSource(data.data.value.source || data.data.value.supplyInsttName),
              data.data.value.regionSido || data.data.value.brtcName || '전국',
            ]
              .filter(Boolean)
              .join(' · ')
          }}
        </p>
        <p v-if="!isNotice && data.data.value.blocks?.summaryText && !Object.entries(data.data.value.blocks).some(([key,value]) => key !== 'summaryText' && value)" class="notice">현재 공식 목록 요약만 제공돼요. 자격과 신청 서류는 공식 페이지에서 확인해 주세요.</p>
        <template v-if="!applying"
          ><section
            v-for="(value, key) in data.data.value.blocks || {}"
            :key="key"
            class="housing-section stack"
          >
            <h3>{{ blockLabels[key] || key }}</h3>
            <p>{{ value || '공식 원문에서 확인해 주세요.' }}</p>
          </section>
          <dl v-if="isNotice" class="detail-rows">
            <div
              v-for="(value, key) in {
                모집기간: [data.data.value.beginYmd, data.data.value.endYmd]
                  .filter(Boolean)
                  .join(' ~ '),
                주택유형: data.data.value.houseTypeName,
                공급기관: data.data.value.supplyInsttName,
                주소: data.data.value.fullAddress,
                문의: data.data.value.contactText,
              }"
              :key="key"
            >
              <dt>{{ key }}</dt>
              <dd>{{ value || '원문 확인' }}</dd>
            </div>
          </dl></template
        >
        <section v-else class="stack apply-suite">
          <!-- 1. AI 비서 맞춤 신청 브리핑 -->
          <div class="panel stack apply-ai-card">
            <div class="section-heading">
              <div class="apply-ai-title">
                <AiAdvisorAvatar :size="48" :thinking="busy" />
                <div>
                  <span class="eyebrow">AI 비서 브리핑</span>
                  <h3>내 조건으로 신청 가이드 정리하기</h3>
                </div>
              </div>
              <button
                type="button"
                class="button button-secondary apply-compact-btn"
                :disabled="busy"
                @click="requestBriefing"
              >
                {{ busy ? '정리 중…' : answer ? '다시 브리핑' : 'AI 브리핑 받기' }}
              </button>
            </div>
            <p v-if="!answer && !error" class="muted housing-caption">
              방금 입력한 조건과 정책 원문을 대조해 핵심 자격·준비 서류·신청 방법을 한눈에 정리해
              드려요.
            </p>
            <LoadingSkeleton v-if="busy && !answer" layout="answer" label="신청 안내를 정리하고 있어요." /><ResourceState :error="error" @retry="requestBriefing" />
            <div v-skeleton="busy" v-if="answer" class="housing-burden-result stack">
              <p class="apply-answer">{{ answer.answer }}</p>
              <ul v-if="answer.citations?.length" class="apply-citations">
                <li v-for="citation in answer.citations" :key="citation.resourceId">
                  <a
                    v-if="safeExternalUrl(citation.sourceUrl)"
                    :href="safeExternalUrl(citation.sourceUrl)"
                    target="_blank"
                    rel="noopener noreferrer"
                    >{{ citation.sectionLabel }} ↗</a
                  >
                </li>
              </ul>
            </div>
          </div>

          <!-- 2. 준비 서류 체크리스트 + 발급처 바로가기 -->
          <div class="panel stack">
            <div class="section-heading">
              <div>
                <h3>준비 서류 체크리스트</h3>
                <p class="muted housing-caption">
                  {{ checks.length }} / {{ docChecklist.length }}개 확인 완료
                </p>
              </div>
              <button
                type="button"
                class="button apply-compact-btn"
                :class="isBookmarked ? 'button-secondary' : 'button-outline'"
                :disabled="bookmarkBusy || bookmark.loading.value"
                @click="toggleBookmark"
              >
                {{ bookmarkBusy ? '저장 중…' : isBookmarked ? '관심 정책 해제' : '관심 정책 저장' }}
              </button>
            </div>
            <ResourceState
              skeleton="rows" :rows="2" :loading="bookmark.loading.value" :error="bookmarkError || bookmark.error.value"
              @retry="bookmark.reload"
            />
            <div class="apply-progress">
              <span :style="{ width: checkProgress + '%' }"></span>
            </div>
            <div v-if="allChecked" class="notice" role="status">
              <strong>모든 준비 항목을 확인했어요!</strong> 아래 공식 신청 페이지에서 바로 진행해
              보세요.
            </div>
            <div class="stack">
              <div v-for="doc in docChecklist" :key="doc.id" class="apply-doc-row">
                <label class="apply-doc-label">
                  <input v-model="checks" type="checkbox" :value="doc.id" />
                  <span>
                    <strong>{{ doc.label }}</strong>
                    <small class="muted">{{ doc.desc }}</small>
                  </span>
                </label>
                <a
                  v-if="doc.url"
                  class="apply-doc-link"
                  :href="doc.url"
                  target="_blank"
                  rel="noopener noreferrer"
                  >{{ doc.linkLabel }}</a
                >
              </div>
            </div>
          </div>

          <!-- 3. 지원금 반영 예상 월 부담 참고 (Feat 1 연결) -->
          <div class="panel stack">
            <div class="section-heading">
              <div>
                <span class="eyebrow">월 부담 참고 비교</span>
                <h3>지원금을 받는다면 내 월세 부담은?</h3>
              </div>
              <div class="apply-chip-group">
                <button
                  v-for="amt in [10, 20, 30]"
                  :key="amt"
                  type="button"
                  class="apply-chip"
                  :class="{ active: assumedSupportManwon === amt }"
                  @click="assumedSupportManwon = amt"
                >
                  월 {{ amt }}만 원
                </button>
              </div>
            </div>
            <div class="apply-sim-box">
              <div>
                <span class="muted">현재 입력 월세·관리비</span>
                <strong>{{ won(baseMonthlyWon) }}</strong>
              </div>
              <span class="apply-arrow" aria-hidden="true">→</span>
              <div>
                <span class="muted">월 {{ assumedSupportManwon }}만 원 가정 시</span>
                <strong class="apply-highlight">{{ won(simulatedMonthlyWon) }}</strong>
              </div>
            </div>
            <p class="muted housing-caption">
              예상 절감 참고치이며 실제 지원 금액은 공고 원문 기준에 따라 달라집니다.
            </p>
          </div>
        </section>
        <a
          v-if="source"
          class="button housing-source-link"
          :class="applying && allChecked ? 'button-primary' : 'button-outline'"
          :href="source"
          target="_blank"
          rel="noopener noreferrer"
          >공식 원문 {{ applying ? '및 신청 페이지 ' : '' }}보기 ↗</a
        >
        <p v-else class="notice">확인된 공식 링크가 없어요. 공급 기관의 원문을 확인해 주세요.</p>
        <section v-if="applying" class="housing-section stack">
          <h3>다음에 함께 살펴보면 좋아요</h3>
          <div class="housing-card-grid">
            <RouterLink class="panel home-destination" :to="{ name: 'expense-calculator' }">
              <span class="eyebrow">월 부담 계산</span>
              <strong>예상 월세·대출 이자 계산하기</strong>
              <p class="muted housing-caption">주거비 부담을 미리 시뮬레이션해 보세요.</p>
            </RouterLink>
            <RouterLink class="panel home-destination" :to="{ name: 'policies' }">
              <span class="eyebrow">맞춤 정책</span>
              <strong>다른 주거 지원 더 살펴보기</strong>
              <p class="muted housing-caption">내 조건에 맞는 정책 목록으로 돌아가요.</p>
            </RouterLink>
          </div>
        </section>
        <ul v-if="data.data.value.resources?.length" class="stack">
          <li v-for="resource in data.data.value.resources" :key="resource.id">
            <a
              v-if="safeExternalUrl(resource.resourceUrl)"
              :href="safeExternalUrl(resource.resourceUrl)"
              target="_blank"
              rel="noopener noreferrer"
              >{{ resource.title }} ↗</a
            >
          </li>
        </ul>
      </article>
      <section v-if="!applying" class="housing-section stack">
        <div class="apply-ai-title">
          <AiAdvisorAvatar :size="48" :thinking="busy" />
          <div>
            <span class="eyebrow">AI 비서 Q&amp;A</span>
            <h2>AI 비서에게 원문 물어보기</h2>
          </div>
        </div>
        <div class="housing-inline-actions">
          <button
            type="button"
            class="button button-secondary"
            :disabled="busy"
            @click="quickAsk('어떤 서류가 필요한가요?')"
          >
            필요 서류</button
          ><button
            type="button"
            class="button button-secondary"
            :disabled="busy"
            @click="quickAsk('신청 방법을 알려주세요')"
          >
            신청 방법</button
          ><button
            type="button"
            class="button button-secondary"
            :disabled="busy"
            @click="quickAsk('지원 한도와 금리·조건을 요약해 주세요')"
          >
            한도·조건 요약</button
          ><button
            type="button"
            class="button button-secondary"
            :disabled="busy"
            @click="requestBriefing"
          >
            내 조건으로 가능할까?
          </button>
        </div>
        <LoadingSkeleton v-if="busy && !answer" layout="answer" label="AI 비서가 정책 원문을 확인하고 있어요." />
        <p v-skeleton="busy" v-if="answer" class="housing-burden-result apply-answer">{{ answer.answer }}</p>
        <ul v-if="answer?.citations?.length">
          <li v-for="citation in answer.citations" :key="citation.resourceId">
            <a
              v-if="safeExternalUrl(citation.sourceUrl)"
              :href="safeExternalUrl(citation.sourceUrl)"
              target="_blank"
              rel="noopener noreferrer"
              >{{ citation.sectionLabel }}: {{ citation.excerpt }}</a
            >
          </li>
        </ul>
        <ResourceState :error="error" @retry="ask" />
        <form class="housing-chat-input" @submit.prevent="ask">
          <label class="visually-hidden" for="support-question">정책 질문</label
          ><input
            id="support-question"
            v-model="question"
            required
            minlength="2"
            maxlength="500"
            placeholder="궁금한 내용을 입력하세요"
          /><button class="button button-primary" :disabled="busy || question.trim().length < 2">
            보내기
          </button>
        </form>
      </section>
      <div v-if="!isNotice && !applying" class="housing-actions">
        <RouterLink class="button button-secondary" :to="{ name: 'policies' }">이전</RouterLink
        ><RouterLink
          class="button button-primary"
          :to="{ name: 'policy-apply', params: { policyId: id }, query: route.query }"
          >신청 준비</RouterLink
        >
      </div>
      <AiSupportDrawer
        :key="route.path" :hide-briefing="isNotice" :policy-title="data.data.value.title"
        :busy="busy"
        :answer="answer"
        :error="error"
        @ask="quickAsk"
        @briefing="requestBriefing"
    /></div>
  </section>
</template>

<style scoped>
.apply-suite {
  gap: 20px;
}
.apply-ai-title {
  display: flex;
  align-items: center;
  gap: 12px;
}
.apply-ai-title > div {
  display: grid;
  gap: 2px;
}
.apply-compact-btn {
  min-height: 40px;
  padding: 8px 14px;
  font-size: 13.5px;
}
.apply-answer {
  white-space: pre-line;
  line-height: 1.65;
  font-size: 15px;
}
.apply-citations {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  list-style: none;
  padding: 0;
  margin: 0;
  font-size: 13px;
}
.apply-progress {
  height: 6px;
  border-radius: 999px;
  background: #e9eef8;
  overflow: hidden;
}
.apply-progress > span {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: var(--primary);
  transition: width 0.25s ease;
}
.apply-doc-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #f8fafd;
}
.apply-doc-label {
  display: flex;
  align-items: flex-start;
  gap: 12px;
  cursor: pointer;
}
.apply-doc-label input {
  width: 19px;
  height: 19px;
  margin-top: 2px;
  accent-color: var(--primary);
}
.apply-doc-label span {
  display: grid;
  gap: 2px;
}
.apply-doc-label strong {
  font-size: 15px;
}
.apply-doc-label small {
  font-size: 13px;
}
.apply-doc-link {
  flex: none;
  font-size: 13px;
  font-weight: 700;
  white-space: nowrap;
}
.apply-chip-group {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.apply-chip {
  padding: 6px 12px;
  border: 1px solid var(--border);
  border-radius: 999px;
  background: var(--surface);
  font-size: 13px;
  font-weight: 600;
  color: var(--muted);
}
.apply-chip.active {
  border-color: var(--primary);
  background: var(--primary-soft);
  color: var(--primary-text);
}
.apply-sim-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 18px 20px;
  border-radius: 14px;
  background: var(--primary-soft);
}
.apply-sim-box > div {
  display: grid;
  gap: 4px;
}
.apply-sim-box strong {
  font-size: 20px;
  font-variant-numeric: tabular-nums;
}
.apply-highlight {
  color: var(--primary-text);
}
.apply-arrow {
  font-size: 20px;
  color: var(--muted);
}
@media (max-width: 720px) {
  .apply-doc-row {
    flex-direction: column;
    align-items: flex-start;
  }
  .apply-sim-box {
    flex-direction: column;
    align-items: flex-start;
  }
  .apply-arrow {
    transform: rotate(90deg);
  }
}
</style>
