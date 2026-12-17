<script setup>
import { computed, onScopeDispose, onWatcherCleanup, ref, shallowRef, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  answerConsultation,
  getConsultation,
  reanalyzeConsultation,
} from '../../api/consultations.js'
import { fieldError } from '../../api/http.js'
import ResourceState from '../../components/common/ResourceState.vue'
import {
  conditionLabels,
  displayDateTime,
  factSourceLabels,
  factValue,
  judgementLabels,
  sourceTypeLabels,
} from '../../utils/consultation.js'
import { todayInKorea, won } from '../../utils/lease.js'

const POLL_INTERVAL_MS = 2000

const route = useRoute()
const consultation = shallowRef(null)
const loading = ref(true)
const loadError = shallowRef(null)
const pollError = shallowRef(null)
const answerValue = ref('')
const submitting = ref(false)
const actionError = shallowRef(null)
let controller

const question = computed(() => consultation.value?.question)
const analysis = computed(() => consultation.value?.analysis)
const result = computed(() => analysis.value?.result)
// 근거 번호: 응답의 citations 순서대로 [1], [2] …
const citationNumbers = computed(
  () => new Map((analysis.value?.citations ?? []).map((c, index) => [c.citationId, index + 1])),
)

async function load({ silent = false } = {}) {
  controller?.abort()
  controller = new AbortController()
  const { signal } = controller
  if (!silent) {
    loading.value = true
    loadError.value = null
  }
  try {
    const data = await getConsultation(route.params.caseId, signal)
    if (signal.aborted) return
    consultation.value = data
    pollError.value = null
  } catch (failure) {
    if (signal.aborted) return
    if (silent) pollError.value = failure
    else loadError.value = failure
  } finally {
    if (!signal.aborted) loading.value = false
  }
}

watch(
  () => route.params.caseId,
  () => {
    consultation.value = null
    void load()
  },
  { immediate: true },
)

// 분석 중이면 2초마다 다시 읽는다. 응답마다 새 객체가 들어오므로 다음 폴링이 다시 예약된다.
watch(consultation, (current) => {
  if (current?.status !== 'ANALYZING') return
  const timer = setTimeout(() => load({ silent: true }), POLL_INTERVAL_MS)
  onWatcherCleanup(() => clearTimeout(timer))
})

// 질문이 바뀌면 입력값을 비운다
watch(
  () => question.value?.questionId,
  () => {
    answerValue.value = ''
    actionError.value = null
  },
)

onScopeDispose(() => controller?.abort())

async function act(action) {
  if (submitting.value) return
  submitting.value = true
  actionError.value = null
  try {
    controller?.abort()
    consultation.value = await action()
  } catch (failure) {
    actionError.value = failure
    // 다른 탭에서 먼저 답했으면 최신 상태를 다시 읽는다
    if (failure.code === 'CONSULTATION_STATE_CONFLICT') await load({ silent: true })
  } finally {
    submitting.value = false
  }
}

function answer(unknown) {
  const caseId = consultation.value.caseId
  const body = { questionId: question.value.questionId, unknown }
  if (!unknown) body.value = answerValue.value
  return act(() => answerConsultation(caseId, body))
}

function reanalyze() {
  const caseId = consultation.value.caseId
  return act(() => reanalyzeConsultation(caseId))
}

function citationRefs(ids) {
  return (ids ?? [])
    .map((id) => citationNumbers.value.get(id))
    .filter(Boolean)
    .map((n) => '[' + n + ']')
    .join(' ')
}
</script>

<template>
  <section class="page page-detail" aria-labelledby="case-title">
    <p class="breadcrumb">
      <RouterLink
        v-if="consultation"
        :to="{ name: 'lease-detail', params: { leaseId: consultation.leaseId } }"
        >내 계약 상세</RouterLink
      >
      <RouterLink v-else :to="{ name: 'refunds' }">반환 상담</RouterLink>
    </p>
    <h1 id="case-title">보증금 반환 상담</h1>

    <ResourceState
      v-if="loading || loadError"
      :loading="loading"
      :error="loadError"
      back="/refunds"
      @retry="load()"
    />
    <div v-else class="case-content">
      <!-- B-09 추가 질문 -->
      <form
        v-if="consultation.status === 'NEEDS_INFO' && question"
        class="panel stack"
        @submit.prevent="answer(false)"
      >
        <p class="muted">남은 질문 {{ consultation.pendingQuestionCount }}개</p>
        <h2>{{ question.text }}</h2>
        <p v-if="question.evidenceDocument" class="muted">
          확인할 서류: {{ question.evidenceDocument }}
        </p>
        <label v-if="question.answerType === 'DATE'" class="select-field">
          날짜
          <input
            v-model="answerValue"
            class="date-input"
            type="date"
            :max="question.questionId === 'MOVE_OUT_DATE' ? undefined : todayInKorea()"
            :disabled="submitting"
            required
          />
        </label>
        <fieldset v-else class="choice-group" :disabled="submitting">
          <legend class="visually-hidden">선택지</legend>
          <label v-for="option in question.options" :key="option.value" class="choice">
            <input v-model="answerValue" type="radio" :value="option.value" required />
            {{ option.label }}
          </label>
        </fieldset>
        <p v-if="actionError" class="status-error" role="alert">
          {{ fieldError(actionError, 'value') || actionError.message }}
        </p>
        <div class="button-row">
          <button
            v-if="question.allowUnknown"
            class="button button-outline"
            type="button"
            :disabled="submitting"
            @click="answer(true)"
          >
            모름
          </button>
          <button class="button button-primary" type="submit" :disabled="submitting">
            답변 제출
          </button>
        </div>
      </form>

      <section
        v-else-if="consultation.status === 'ANALYZING'"
        class="panel stack"
        role="status"
        aria-live="polite"
      >
        <h2>계약과 근거를 함께 확인하고 있어요</h2>
        <p class="muted">잠시만 기다려 주세요. 결과가 나오면 이 화면에 바로 보여 드려요.</p>
        <p v-if="pollError" class="status-error" role="alert">
          {{ pollError.message }}
          <button class="button button-secondary" type="button" @click="load({ silent: true })">
            다시 확인
          </button>
        </p>
      </section>

      <section v-else-if="consultation.status === 'FAILED'" class="panel stack">
        <h2>상담을 마치지 못했어요</h2>
        <p class="muted">{{ consultation.failure?.message }}</p>
        <p v-if="analysis" class="muted">아래는 이전에 받은 결과예요.</p>
        <p v-if="actionError" class="status-error" role="alert">{{ actionError.message }}</p>
        <button
          class="button button-primary"
          type="button"
          :disabled="submitting"
          @click="reanalyze"
        >
          다시 분석
        </button>
      </section>

      <!-- B-10 결과 -->
      <template v-if="result && consultation.status !== 'ANALYZING'">
        <section class="result-head" aria-labelledby="judgement-title">
          <p class="muted">판단 결과</p>
          <h2 id="judgement-title" :class="'judgement judgement-' + result.judgement">
            {{ judgementLabels[result.judgement] }}
          </h2>
          <p>{{ result.summary }}</p>
          <dl class="detail-rows">
            <div>
              <dt>돌려받아야 할 보증금</dt>
              <dd>{{ won(result.remaining) }}</dd>
            </div>
          </dl>
        </section>

        <section v-if="result.conditions.length" aria-labelledby="conditions-title">
          <h2 id="conditions-title">보호 조건</h2>
          <ul class="plain-list">
            <li v-for="(condition, index) in result.conditions" :key="index" class="condition">
              <span :class="'tag tag-' + condition.status">{{
                conditionLabels[condition.status]
              }}</span>
              <span
                >{{ condition.description }}
                <small class="muted">{{ citationRefs(condition.citationIds) }}</small></span
              >
            </li>
          </ul>
        </section>

        <section v-if="result.procedures.length" aria-labelledby="procedures-title">
          <h2 id="procedures-title">이렇게 진행해 보세요</h2>
          <ol class="procedure-list">
            <li v-for="step in result.procedures" :key="step.order">
              <h3>
                {{ step.title }}
                <small class="muted">{{ citationRefs(step.citationIds) }}</small>
              </h3>
              <p>{{ step.description }}</p>
              <p v-if="step.documents.length" class="muted">
                준비 서류: {{ step.documents.join(', ') }}
              </p>
            </li>
          </ol>
        </section>

        <section v-if="result.pendingChecks.length" aria-labelledby="pending-title">
          <h2 id="pending-title">더 확인하면 좋아요</h2>
          <ul class="plain-list">
            <li v-for="(check, index) in result.pendingChecks" :key="index">
              {{ check.description }}
              <small v-if="check.evidenceDocument" class="muted"
                >· {{ check.evidenceDocument }}</small
              >
            </li>
          </ul>
        </section>

        <section v-if="result.precedentComparisons.length" aria-labelledby="precedent-title">
          <h2 id="precedent-title">비슷한 판례와 다른 점</h2>
          <ul class="plain-list">
            <li v-for="item in result.precedentComparisons" :key="item.citationId">
              {{ citationRefs([item.citationId]) }} {{ item.difference }}
            </li>
          </ul>
        </section>

        <section v-if="analysis.citations.length" aria-labelledby="citations-title">
          <h2 id="citations-title">근거</h2>
          <ol class="citation-list">
            <li v-for="citation in analysis.citations" :key="citation.citationId">
              <p>
                <strong>[{{ citationNumbers.get(citation.citationId) }}]</strong>
                {{ sourceTypeLabels[citation.sourceType] }} · {{ citation.title }}
                {{ citation.locator }}
                <small class="muted">({{ citation.sourceVersion }})</small>
              </p>
              <blockquote>{{ citation.quotedText }}</blockquote>
              <a :href="citation.sourceUrl" target="_blank" rel="noopener noreferrer">원문 보기</a>
            </li>
          </ol>
        </section>

        <p class="notice">{{ result.disclaimer }}</p>
        <p class="muted analyzed-at">
          {{ displayDateTime(analysis.createdAt) }} 분석 · {{ analysis.modelVersion }}
        </p>
        <div v-if="consultation.status === 'COMPLETED'" class="button-row">
          <RouterLink
            class="button button-secondary"
            :to="{ name: 'lease-detail', params: { leaseId: consultation.leaseId } }"
            >계약 상세로</RouterLink
          >
          <button
            class="button button-outline"
            type="button"
            :disabled="submitting"
            @click="reanalyze"
          >
            다시 분석
          </button>
        </div>
        <p v-if="actionError && consultation.status === 'COMPLETED'" class="status-error">
          {{ actionError.message }}
        </p>
      </template>

      <details class="facts">
        <summary>상담에 쓴 정보 보기</summary>
        <dl class="detail-rows">
          <div v-for="fact in consultation.facts" :key="fact.key">
            <dt>
              {{ fact.label }}
              <small>· {{ factSourceLabels[fact.source] }}</small>
            </dt>
            <dd>{{ factValue(fact) }}</dd>
          </div>
        </dl>
      </details>
    </div>
  </section>
</template>

<style scoped>
.case-content {
  display: grid;
  gap: 28px;
}
.case-content > section + section {
  border-top: 1px solid var(--border);
  padding-top: 20px;
}
.case-content h2 {
  margin-bottom: 8px;
}
.date-input {
  min-height: 56px;
  padding: 10px 14px;
  border: 1px solid #bbc4ce;
  border-radius: 12px;
  font-weight: 400;
}
.choice-group {
  display: grid;
  gap: 8px;
  margin: 0;
  padding: 0;
  border: 0;
}
.choice {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 52px;
  padding: 10px 14px;
  border: 1px solid var(--border);
  border-radius: 12px;
}
.choice:has(input:checked) {
  border-color: var(--primary);
  background: var(--primary-soft);
}
.judgement {
  font-size: 26px;
}
.judgement-CLAIMABLE {
  color: var(--success);
}
.judgement-DIFFICULT {
  color: var(--danger);
}
.judgement-NEEDS_MORE_INFO {
  color: var(--primary-text);
}
.plain-list {
  display: grid;
  gap: 10px;
  margin: 0;
  padding: 0;
  list-style: none;
}
.condition {
  display: flex;
  align-items: baseline;
  gap: 10px;
}
.tag {
  flex: none;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 700;
  background: var(--primary-soft);
  color: var(--primary-text);
}
.tag-MET {
  background: #ecfdf3;
  color: var(--success);
}
.tag-NOT_MET {
  background: var(--danger-soft);
  color: var(--danger);
}
.procedure-list,
.citation-list {
  display: grid;
  gap: 16px;
  margin: 0;
  padding-left: 20px;
}
.citation-list {
  list-style: none;
  padding-left: 0;
}
blockquote {
  margin: 6px 0;
  padding: 8px 12px;
  border-left: 3px solid var(--border);
  color: var(--muted);
  white-space: pre-line;
}
.analyzed-at {
  font-size: 14px;
}
.facts summary {
  cursor: pointer;
  color: var(--primary-text);
  padding-block: 10px;
}
.facts small {
  font-size: 12px;
}
</style>
