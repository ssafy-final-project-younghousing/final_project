<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, ref, watch, onBeforeUnmount } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useHousingStore } from '../../stores/housing.js'
import { createRequestKeys } from "../../api/requestKeys.js"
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

// 설문 완료 직후 분석 인터스티셜 (Labor Illusion)
const analyzing = ref(false)
const progress = ref(0)
let progressTimer = null
let analyzeStartedAt = 0
const minimumAnalyzeDuration = 15_000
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
  const remaining = minimumAnalyzeDuration - (Date.now() - analyzeStartedAt)
  if (remaining > 0) {
    progressTimer = setTimeout(finishAnalyze, remaining)
    return
  }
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
  if (elapsed >= minimumAnalyzeDuration) {
    finishAnalyze()
    return
  }
  const fraction = elapsed / minimumAnalyzeDuration
  const eased =
    fraction < 0.82 ? (fraction / 0.82) * 0.9 : 0.9 + ((fraction - 0.82) / 0.18) * 0.1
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
    if (submitted.value) return searchPolicies({ q: submitted.value, page: page.value }, signal)
    const {
      ageBand,
      regionSido,
      regionSigungu,
      householdType,
      householdSize,
      incomeBand,
      isHomeless,
    } = store.profile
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
const selectedIndex = ref(0)
const selected = computed(() => data.data.value?.items?.[selectedIndex.value])
const reply = ref(null), asking = ref(false), failure = ref(null)
const keyFor = createRequestKeys()
let active
watch(selected, () => {
  active?.abort()
  asking.value = false
  reply.value = failure.value = null
}, { flush: 'sync' })
watch(data.data, () => { selectedIndex.value = 0 })
onBeforeUnmount(() => active?.abort())
async function ask(userQuestion) {
  const item = selected.value
  if (!item || asking.value) return
  const kind = notices.value ? 'notices' : 'policies'
  const id = item.noticeId || item.policyId
  const json = notices.value ? { userQuestion } : { userQuestion, policyVersionId: item.policyVersionId }
  active = new AbortController()
  const { signal } = active
  asking.value = true
  failure.value = reply.value = null
  try {
    const result = await askSupport(kind, id, json, keyFor({kind,id,json}), signal)
    if (!signal.aborted) reply.value = result
  } catch (e) {
    if (!signal.aborted) failure.value = e
  } finally {
    if (!signal.aborted) asking.value = false
  }
}
function search() {
  if (query.value.trim() && query.value.trim().length < 2) return
  submitted.value = query.value.trim()
  page.value = 0
}
</script>
<template>
  <section class="page page-wide housing-page">
    <JourneyStepper
      :steps="['조건 입력', '지원 탐색', '원문 확인', '신청 준비']"
      :current="2"
      :reachable="2"
      @select="$event === 1 && router.push({ name: 'support-profile' })"
    />
    <template v-if="!analyzing">
      <PageHeading title="나에게 맞는 주거 지원" />
      <div class="housing-list-toolbar">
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
            <span class="analyze-badge">AI 비서 분석 중</span>
            <h2>내 조건에 맞는 주거 지원을<br />찾고 있어요</h2>
          </div>
        </div>
        <div class="analyze-meter">
          <div class="analyze-meter-head">
            <span class="muted">분석 진행률</span>
            <strong>{{ progress }}%</strong>
          </div>
          <div class="analyze-track">
            <span :style="{ width: progress + '%' }"></span>
          </div>
        </div>
        <ul class="analyze-steps">
          <li
            v-for="(item, index) in analyzeSteps"
            :key="item.label"
            :class="stepState(index)"
          >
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

    <div v-else class="housing-support-layout">
      <aside class="panel stack">
        <h2>검색 조건</h2>
        <p>{{ store.profile.regionSido || '전국' }} {{ store.profile.regionSigungu }}</p>
        <p class="muted housing-caption">
          모르는 조건은 확인 필요로 표시해요. 최종 자격은 공고 원문에서 확인하세요.
        </p>
        <RouterLink class="button button-secondary" :to="{ name: 'support-profile' }"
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
        <h2>{{ notices ? '모집공고' : '추천 정책' }} {{ data.data.value?.total ?? 0 }}건</h2>
        <ResourceState :has-content="Boolean(data.data.value?.items.length)" skeleton="policies"
          :loading="data.loading.value"
          :error="data.error.value"
          @retry="data.reload"
        /><div class="skeleton-inline" v-skeleton="data.loading.value" v-if="data.data.value"
          ><article
            v-for="(item, idx) in data.data.value.items"
            :key="item.policyId || item.noticeId"
            v-reveal="idx"
            class="housing-support-item reveal-item"
          >
            <span class="housing-status">{{
              notices ? item.statusName : stateLabel(item.matchState)
            }}</span>
            <h2>{{ item.title }}</h2>
            <p class="muted">
              {{
                item.summarySnippet ||
                [item.supplyInsttName, item.brtcName, item.signguName].filter(Boolean).join(' · ')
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
              >{{ notices ? '모집 조건과 공고 상세' : '추천 이유와 정책 상세' }}</RouterLink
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
          </div></div>
      </section>
    </div>
    <AiSupportDrawer v-if="!analyzing && selected" :policy-title="notices ? '모집공고' : '지원 정책'"
      :busy="asking" :answer="reply" :error="failure" :context-id="String(selected.policyId || selected.noticeId)"
      @ask="ask">
      <label class="stack">상담 대상
        <select v-model="selectedIndex" class="button button-outline" style="width:100%; min-width:0">
          <option v-for="(item,index) in data.data.value.items" :key="item.policyId || item.noticeId" :value="index">{{ item.title }}</option>
        </select>
      </label>
    </AiSupportDrawer>
  </section>
</template>

<style scoped>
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
