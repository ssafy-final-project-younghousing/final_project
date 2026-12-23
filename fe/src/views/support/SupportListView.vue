<script setup>
import { contextualQuestion } from '../../utils/supportQuestion.js'
import SupportHomeContext from '../../components/housing/SupportHomeContext.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, ref, watch, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useHousingStore } from '../../stores/housing.js'
import { createRequestKeys } from '../../api/requestKeys.js'
import { askSupport, getPolicies, searchPolicies, getNotices } from '../../api/support.js'
import { useResource } from '../../composables/useResource.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import JourneyStepper from '../../components/housing/JourneyStepper.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import AiAdvisorAvatar from '../../components/housing/AiAdvisorAvatar.vue'
import AiSupportDrawer from '../../components/housing/AiSupportDrawer.vue'
import { stateLabel } from '../../utils/housing.js'
const route = useRoute(),
  router = useRouter(),
  store = useHousingStore(),
  query = ref(''),
  submitted = ref(''),
  page = ref(0)
const notices = computed(() => route.name === 'notices')

const fromHome = computed(() => Boolean(store.supportHome && !notices.value && !route.query.all))

// 설문 제출 직후에만 실행하는 전환 화면
const analyzing = ref(false)
const progress = ref(0)
let progressTimer = null
let analyzeStartedAt = 0
const analyzeDuration = 6_500
const analyzeSteps = [
  { at: 28, label: '입력한 연령·가구·지역 조건을 확인하고 있어요' },
  { at: 68, label: '중앙부처·지자체 주거 지원 정책을 대조하고 있어요' },
  { at: 96, label: '나에게 맞는 지원 정책을 정리하고 있어요' },
]

function stepState(index) {
  const target = analyzeSteps[index].at
  if (progress.value >= target) return 'done'
  const prev = index === 0 ? 0 : analyzeSteps[index - 1].at
  if (progress.value >= prev) return 'active'
  return 'pending'
}

function finishAnalyze() {
  clearTimeout(progressTimer)
  progress.value = 100
  analyzing.value = false
  if (route.query.analyze) {
    const nextQuery = { ...route.query }
    delete nextQuery.analyze
    router.replace({ name: route.name, query: nextQuery })
  }
}

const analyzeMood = computed(() => {
  if (progress.value >= 86) return 'happy'
  if (progress.value >= 46) return 'focus'
  return 'thinking'
})

function scheduleNextTick() {
  const elapsed = Date.now() - analyzeStartedAt
  if (elapsed >= analyzeDuration) {
    finishAnalyze()
    return
  }
  const fraction = elapsed / analyzeDuration
  const eased = fraction < 0.82 ? (fraction / 0.82) * 0.9 : 0.9 + ((fraction - 0.82) / 0.18) * 0.1
  progress.value = Math.min(99, 6 + Math.floor(94 * eased))
  progressTimer = setTimeout(scheduleNextTick, 250)
}

watch(
  () => route.query.analyze,
  (val) => {
    clearTimeout(progressTimer)
    if (val === '1' && !notices.value) {
      analyzing.value = true
      progress.value = 6
      analyzeStartedAt = Date.now()
      scheduleNextTick()
    } else {
      analyzing.value = false
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => clearTimeout(progressTimer))

// 스크롤 시 아래에서 위로 부드럽게 등장하는 디렉티브
const vReveal = {
  mounted(el, binding) {
    const reduced = window.matchMedia('(prefers-reduced-motion: reduce)').matches
    if (reduced) {
      el.classList.add('is-visible')
      return
    }
    const delay = Math.min(Number(binding.value || 0) * 55, 220)
    el.style.transitionDelay = `${delay}ms`
    const observer = new IntersectionObserver(
      (entries) => {
        entries.forEach((entry) => {
          if (entry.isIntersecting) {
            el.classList.add('is-visible')
            observer.disconnect()
          }
        })
      },
      { threshold: 0.08, rootMargin: '0px 0px -24px 0px' },
    )
    observer.observe(el)
    el._revealObserver = observer
  },
  unmounted(el) {
    el._revealObserver?.disconnect()
  },
}
const data = useResource(
  (key, signal) => {
    if (notices.value) return getNotices({ q: submitted.value, page: page.value }, signal)
    if (submitted.value)
      return searchPolicies(
        {
          q: submitted.value,
          page: page.value,
          ...(!route.query.all && store.supportHome
            ? {
                regionSido: store.policyFilters.regionSido,
                regionSigungu: store.policyFilters.regionSigungu,
              }
            : {}),
        },
        signal,
      )
    const {
      ageBand,
      regionSido,
      regionSigungu,
      householdType,
      householdSize,
      incomeBand,
      isHomeless,
    } = store.policyFilters
    return getPolicies(
      route.query.all
        ? { page: page.value }
        : {
            ageBand,
            regionSido,
            regionSigungu,
            householdType,
            householdSize,
            incomeBand,
            isHomeless,
            page: page.value,
          },
      signal,
    )
  },
  () => [notices.value, submitted.value, page.value, route.query.all],
)
watch(data.error, (failure) => {
  if (failure && analyzing.value) finishAnalyze()
})
const selectedIndex = ref(0)
const selected = computed(() => data.data.value?.items?.[selectedIndex.value])
const reply = ref(null),
  asking = ref(false),
  failure = ref(null)
const keyFor = createRequestKeys()
let active
watch(
  selected,
  () => {
    active?.abort()
    asking.value = false
    reply.value = failure.value = null
  },
  { flush: 'sync' },
)
watch(data.data, () => {
  selectedIndex.value = 0
})
onBeforeUnmount(() => active?.abort())
async function ask(question) {
  const userQuestion = contextualQuestion(question, store)
  const item = selected.value
  if (!item || asking.value) return
  const kind = notices.value ? 'notices' : 'policies'
  const id = item.noticeId || item.policyId
  const json = notices.value
    ? { userQuestion }
    : { userQuestion, policyVersionId: item.policyVersionId }
  active = new AbortController()
  const { signal } = active
  asking.value = true
  failure.value = reply.value = null
  try {
    const result = await askSupport(kind, id, json, keyFor({ kind, id, json }), signal)
    if (!signal.aborted) reply.value = result
  } catch (e) {
    if (!signal.aborted) failure.value = e
  } finally {
    if (!signal.aborted) asking.value = false
  }
}
const leaseKeyword = computed(() =>
  store.supportHome?.home.leaseType === 'JEONSE' ? '전세' : '월세',
)
function filterBy(keyword) {
  query.value = keyword
  search()
}
function search() {
  if (query.value.trim() && query.value.trim().length < 2) return
  selectedIndex.value = 0
  submitted.value = query.value.trim()
  page.value = 0
}
</script>
<template>
  <section class="page page-wide housing-page">
    <JourneyStepper
      v-if="!fromHome"
      :steps="['조건 입력', '지원 탐색', '원문 확인', '신청 준비']"
      :current="2"
      :reachable="2"
      @select="$event === 1 && router.push({ name: 'support-profile' })"
    />
    <template v-if="!analyzing">
      <SupportHomeContext
        ><PageHeading
          :title="store.supportHome?.regionOnly ? '지역별 주거 지원' : '나에게 맞는 주거 지원'"
        />
      </SupportHomeContext>
      <div v-if="!fromHome" class="housing-list-toolbar">
        <nav class="housing-tabs" aria-label="지원 유형">
          <RouterLink :to="{ name: 'policies' }" :class="{ selected: !notices }"
            >지원 정책</RouterLink
          ><RouterLink :to="{ name: 'notices' }" :class="{ selected: notices }"
            >모집공고</RouterLink
          >
        </nav>
      </div>
    </template>
    <div v-if="analyzing" class="analyze-overlay" role="status" aria-live="polite">
      <div class="analyze-card">
        <div class="analyze-head">
          <AiAdvisorAvatar :size="68" thinking :mood="analyzeMood" />
          <div>
            <span class="analyze-badge">맞춤 정책 찾는 중</span>
            <h2>내 조건에 맞는 주거 지원을<br />찾고 있어요</h2>
          </div>
        </div>
        <div class="analyze-meter">
          <div class="analyze-meter-head">
            <span class="muted">추천 준비 중</span>
            <strong>{{ progress }}%</strong>
          </div>
          <div class="analyze-track">
            <span :style="{ width: progress + '%' }"></span>
          </div>
        </div>
        <ul class="analyze-steps">
          <li v-for="(item, index) in analyzeSteps" :key="item.label" :class="stepState(index)">
            <span class="analyze-dot" aria-hidden="true">
              <svg
                v-if="stepState(index) === 'done'"
                width="12"
                height="12"
                viewBox="0 0 16 16"
                fill="none"
              >
                <path
                  d="M3.5 8.5L6.5 11.5L12.5 4.5"
                  stroke="currentColor"
                  stroke-width="2.4"
                  stroke-linecap="round"
                  stroke-linejoin="round"
                />
              </svg>
              <span v-else-if="stepState(index) === 'active'" class="analyze-pulse"></span>
            </span>
            <span>{{ item.label }}</span>
          </li>
        </ul>
      </div>
    </div>

    <div v-else :class="fromHome ? 'home-policies' : 'housing-support-layout'">
      <div v-if="fromHome" class="policy-tools">
        <div class="policy-options" role="group" aria-label="정책 필터">
          <button type="button" :aria-pressed="!submitted" @click="filterBy('')">전체</button>
          <button
            type="button"
            :aria-pressed="submitted === leaseKeyword"
            @click="filterBy(leaseKeyword)"
          >
            {{ leaseKeyword }} 정책만
          </button>
          <RouterLink :to="{ name: 'support-profile' }">
            {{ store.supportHome.regionOnly ? '+ 내 조건 추가' : '내 조건 변경' }}
          </RouterLink>
        </div>
        <form role="search" @submit.prevent="search">
          <input
            type="search"
            v-model="query"
            aria-label="정책명 검색"
            placeholder="정책명 검색"
            minlength="2"
            @search="!query && search()"
          />
          <button type="submit">검색</button>
        </form>
      </div>
      <aside v-else class="panel stack">
        <h2>검색 조건</h2>
        <p v-if="notices || route.query.all">전국</p>
        <p v-else>
          {{ store.policyFilters.regionSido || '전국' }} {{ store.policyFilters.regionSigungu }}
        </p>
        <p class="muted housing-caption">
          {{
            notices
              ? '모집공고는 전국 기준이에요. 공고에서 공급 지역을 확인하세요.'
              : '면적과 보증금·월세 기준은 정책 원문에서 확인하세요.'
          }}
        </p>
        <RouterLink
          v-if="!notices"
          class="button button-secondary"
          :to="{ name: 'support-profile' }"
          >조건 변경</RouterLink
        >
        <form class="stack" @submit.prevent="search">
          <FormField
            v-model="query"
            label="키워드 검색"
            placeholder="2자 이상 입력"
            minlength="2"
          /><button class="button button-outline">검색</button>
        </form>
      </aside>
      <section class="stack">
        <h2>
          {{
            notices
              ? '모집공고'
              : submitted
                ? '정책 검색 결과'
                : store.supportHome?.regionOnly
                  ? '지역·전국 정책'
                  : '추천 정책'
          }}
          {{ data.data.value?.total ?? 0 }}건
        </h2>
        <p
          v-if="
            !route.query.all &&
            data.data.value?.items?.some((item) => item.matchedTopics?.length) &&
            !notices &&
            !submitted &&
            data.data.value?.items.length &&
            !data.data.value.items.some((item) => item.ruleChecks?.length)
          "
          class="notice"
        >
          입력한 조건과 관련된 정책을 먼저 보여드려요. 신청 자격은 정책 상세에서 확인해 주세요.
        </p>
        <ResourceState
          :has-content="Boolean(data.data.value?.items.length)"
          skeleton="policies"
          :loading="data.loading.value"
          :error="data.error.value"
          @retry="data.reload"
        />
        <div class="skeleton-inline" v-skeleton="data.loading.value" v-if="data.data.value">
          <article
            v-for="(item, idx) in data.data.value.items"
            :key="item.policyId || item.noticeId"
            v-reveal="idx"
            class="housing-support-item reveal-item"
          >
            <span
              v-if="notices || (!submitted && !store.supportHome?.regionOnly)"
              class="housing-status"
              >{{ notices ? item.statusName : stateLabel(item.matchState) }}</span
            >
            <h2>{{ item.title }}</h2>
            <p
              v-if="item.matchedTopics?.length && item.matchState !== 'NOT_ELIGIBLE'"
              class="housing-status"
            >
              내 조건과 관련된 키워드 · {{ item.matchedTopics.join(' · ') }}
            </p>
            <p class="muted">
              {{
                item.summarySnippet || [item.brtcName, item.signguName].filter(Boolean).join(' · ')
              }}
            </p>
            <p v-if="item.beginYmd || item.endYmd" class="housing-caption">
              {{ item.beginYmd }} ~ {{ item.endYmd }}
            </p>
            <RouterLink
              class="button button-outline"
              :to="
                notices
                  ? { name: 'notice-detail', params: { noticeId: item.noticeId } }
                  : {
                      name: 'policy-detail',
                      params: { policyId: item.policyId },
                      query: { version: item.policyVersionId },
                    }
              "
              >{{
                notices
                  ? '모집 조건과 공고 상세'
                  : submitted || store.supportHome?.regionOnly
                    ? '정책 상세 보기'
                    : '추천 이유와 정책 상세'
              }}</RouterLink
            >
          </article>
          <div
            v-if="!data.data.value.items.length && !data.loading.value"
            class="housing-zero-state"
          >
            <h2>현재 확인된 자료가 없어요</h2>
            <p class="muted">조건을 바꾸거나 공식 포털에서 최신 지원을 확인해 보세요.</p>
            <a
              class="button button-outline"
              href="https://www.myhome.go.kr/"
              target="_blank"
              rel="noopener noreferrer"
              >마이홈 공식 포털 열기 ↗</a
            >
          </div>
          <div v-if="page || data.data.value.hasMore" class="housing-actions">
            <button class="button button-secondary" :disabled="page === 0" @click="page--">
              이전</button
            ><button
              class="button button-primary"
              :disabled="!data.data.value.hasMore"
              @click="page++"
            >
              다음
            </button>
          </div>
        </div>
      </section>
    </div>
    <AiSupportDrawer
      v-if="!analyzing && selected"
      :policy-title="notices ? '모집공고' : '지원 정책'"
      :busy="asking"
      :answer="reply"
      :error="failure"
      :context-id="String(selected.policyId || selected.noticeId)"
      @ask="ask"
    >
      <label class="stack"
        >상담 대상
        <select
          v-model="selectedIndex"
          class="button button-outline"
          style="width: 100%; min-width: 0"
        >
          <option
            v-for="(item, index) in data.data.value.items"
            :key="item.policyId || item.noticeId"
            :value="index"
          >
            {{ item.title }}
          </option>
        </select>
      </label>
    </AiSupportDrawer>
  </section>
</template>

<style scoped>
.home-policies {
  max-width: 100%;
  min-width: 0;
  overflow-wrap: anywhere;
}
.policy-tools,
.policy-options,
.policy-tools form {
  display: flex;
  align-items: center;
  gap: 8px;
}
.policy-tools,
.policy-options {
  flex-wrap: wrap;
}
.policy-tools {
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 18px;
  margin-bottom: 20px;
  border-bottom: 1px solid #e4e8ef;
}
.policy-tools :is(button, a) {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-height: 42px;
  padding: 0 14px;
  background: white;
  border: 1px solid #dce2eb;
  border-radius: 24px;
  font: inherit;
  font-size: 14px;
  font-weight: 650;
  color: var(--muted);
  text-decoration: none;
  cursor: pointer;
  white-space: nowrap;
}
.policy-tools a,
.policy-tools button:hover {
  color: var(--primary-text);
  background: var(--primary-soft, #f3f6ff);
  border-color: transparent;
}
.policy-options button[aria-pressed='true'] {
  color: white;
  background: var(--primary, #3058dc);
  border-color: transparent;
}
.policy-tools form {
  width: min(100%, 300px);
  border: 1px solid #dce2eb;
  border-radius: 12px;
  padding-left: 14px;
}
.policy-tools input {
  flex: 1;
  min-width: 0;
  border: 0;
  font: inherit;
  background: transparent;
}
.policy-tools form button {
  border: none;
  border-radius: 10px;
  color: var(--primary-text);
}
@media (max-width: 680px) {
  .policy-tools form {
    width: 100%;
  }
  .policy-tools :is(button, a) {
    padding: 0 10px;
    min-height: 44px;
  }
}

.analyze-overlay {
  display: grid;
  place-items: center;
  padding: 32px 0 48px;
}
.analyze-card {
  display: grid;
  gap: 20px;
  width: min(100%, 520px);
  padding: 36px 32px;
  border: 1px solid var(--border);
  border-radius: 24px;
  background: var(--surface);
  box-shadow: 0 12px 32px rgba(49, 87, 232, 0.06);
}
.analyze-head {
  display: flex;
  align-items: center;
  gap: 16px;
}
.analyze-head > div {
  display: grid;
  gap: 6px;
}
.analyze-badge {
  width: fit-content;
  padding: 5px 12px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--primary-text);
  font-size: 13px;
  font-weight: 700;
}
.analyze-card h2 {
  font-size: 24px;
  line-height: 1.4;
  letter-spacing: -0.025em;
}
.analyze-meter {
  display: grid;
  gap: 8px;
}
.analyze-meter-head {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  font-size: 14px;
}
.analyze-meter-head strong {
  font-size: 22px;
  color: var(--primary-text);
  font-variant-numeric: tabular-nums;
}
.analyze-track {
  height: 8px;
  border-radius: 999px;
  background: #e9eef8;
  overflow: hidden;
}
.analyze-track > span {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #3157e8 0%, #5b84f6 100%);
  transition: width 0.34s cubic-bezier(0.22, 1, 0.36, 1);
}
.analyze-steps {
  list-style: none;
  padding: 0;
  margin: 4px 0 0;
  display: grid;
  gap: 12px;
}
.analyze-steps li {
  display: flex;
  align-items: center;
  gap: 11px;
  font-size: 14.5px;
  color: var(--muted);
  transition: color 0.22s ease;
}
.analyze-steps li.active,
.analyze-steps li.done {
  color: var(--text);
  font-weight: 600;
}
.analyze-dot {
  flex: none;
  display: grid;
  place-items: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: #edf1f8;
  color: #ffffff;
  transition:
    background-color 0.22s ease,
    transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.analyze-steps li.active .analyze-dot {
  background: #e4ecff;
}
.analyze-pulse {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--primary);
  animation: analyze-pulse 1.1s ease-in-out infinite;
}
.analyze-steps li.done .analyze-dot {
  background: var(--primary);
  transform: scale(1.04);
}
@keyframes analyze-pulse {
  0%,
  100% {
    transform: scale(0.85);
    opacity: 0.65;
  }
  50% {
    transform: scale(1.18);
    opacity: 1;
  }
}
.reveal-item {
  opacity: 0;
  transform: translateY(20px);
  transition:
    opacity 0.45s cubic-bezier(0.22, 1, 0.36, 1),
    transform 0.45s cubic-bezier(0.22, 1, 0.36, 1);
}
.reveal-item.is-visible {
  opacity: 1;
  transform: translateY(0);
}
@media (prefers-reduced-motion: reduce) {
  .reveal-item {
    opacity: 1;
    transform: none;
    transition: none;
  }
}
</style>
