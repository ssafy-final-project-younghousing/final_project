<script setup>
import LoadingSkeleton from '../../components/common/LoadingSkeleton.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, onScopeDispose, ref, shallowRef, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  answerConsultation,
  getConsultation,
  reanalyzeConsultation,
} from '../../api/consultations.js'
import { getLease } from '../../api/leases.js'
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
import { homeName, todayInKorea, won } from '../../utils/lease.js'

const POLL_INTERVAL_MS = 2000

const route = useRoute()
const consultation = shallowRef(null)
const lease = shallowRef(null)
const loading = ref(true)
const loadError = shallowRef(null)
const pollError = shallowRef(null)
const answerValue = ref('')
const unknownRequested = ref(false)
const submitting = ref(false)
const actionError = shallowRef(null)
let controller
let pollTimer
let actionController

const question = computed(() => consultation.value?.question)
const analysis = computed(() => consultation.value?.analysis)
const analysisStale = computed(
  () =>
    Boolean(analysis.value) &&
    (analysis.value.caseRevision !== consultation.value?.revision ||
      analysis.value.leaseVersionId !== lease.value?.currentTerms.leaseVersionId ||
      analysis.value.result?.remaining !== lease.value?.remaining),
)
const result = computed(() => (analysisStale.value ? null : analysis.value?.result))
// 근거 번호: 응답의 citations 순서대로 [1], [2] …
const citationNumbers = computed(
  () => new Map((analysis.value?.citations ?? []).map((c, index) => [c.citationId, index + 1])),
)

async function load({ silent = false } = {}) {
  clearTimeout(pollTimer)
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
    const currentLease = await getLease(data.leaseId, signal)
    if (signal.aborted) return
    lease.value = currentLease
    consultation.value = data
    pollError.value = null
  } catch (failure) {
    if (signal.aborted) return
    if (silent) pollError.value = failure
    else loadError.value = failure
  } finally {
    if (!signal.aborted) {
      loading.value = false
      schedulePoll()
    }
  }
}

watch(
  () => route.params.caseId,
  () => {
    actionController?.abort()
    clearTimeout(pollTimer)
    submitting.value = false
    actionError.value = null
    consultation.value = null
    lease.value = null
    void load()
  },
  { immediate: true },
)

// 조회 실패에도 분석 상태를 다시 확인한다. 화면 이탈 시 예약을 해제한다.
function schedulePoll() {
  clearTimeout(pollTimer)
  if (consultation.value?.status === 'ANALYZING')
    pollTimer = setTimeout(() => load({ silent: true }), POLL_INTERVAL_MS)
}

// 질문이 바뀌면 입력값을 비운다
watch(
  () => question.value?.questionId,
  () => {
    unknownRequested.value = false
    const checkType = { MOVE_IN_REPORT_DATE: 'MOVE_IN_REPORT', FIXED_DATE: 'FIXED_DATE' }[
      question.value?.questionId
    ]
    answerValue.value = checkType
      ? lease.value?.checks?.find((c) => c.checkType === checkType)?.confirmedDate || ''
      : ''
    actionError.value = null
  },
)

onScopeDispose(() => {
  clearTimeout(pollTimer)
  controller?.abort()
  actionController?.abort()
})

async function act(action) {
  if (submitting.value) return
  const active = new AbortController()
  actionController = active
  submitting.value = true
  actionError.value = null
  try {
    controller?.abort()
    clearTimeout(pollTimer)
    const data = await action(active.signal)
    if (active.signal.aborted) return
    consultation.value = data
    // 다음 질문은 응답에 포함되므로 결과 확인 시에만 계약 정보를 다시 읽는다.
    if (data.status !== 'NEEDS_INFO' || !data.question) await load({ silent: true })
  } catch (failure) {
    if (active.signal.aborted) return
    actionError.value = failure
    // 다른 탭에서 먼저 답했으면 최신 상태를 다시 읽는다
    if (failure.code === 'CONSULTATION_STATE_CONFLICT') await load({ silent: true })
  } finally {
    if (!active.signal.aborted) {
      submitting.value = false
      schedulePoll()
    }
  }
}

function openCalendar(event) {
  const input = event.currentTarget
  if (!event.isTrusted || !input.showPicker || input.disabled) return
  try {
    input.showPicker()
    event.preventDefault()
  } catch {
    // 브라우저가 직접 열기를 제한하면 기본 날짜 입력을 유지한다.
  }
}

function answer(unknown) {
  const caseId = consultation.value.caseId
  const body = { questionId: question.value.questionId, unknown }
  if (!unknown) body.value = answerValue.value
  return act((signal) => answerConsultation(caseId, body, signal))
}

function reanalyze() {
  const caseId = consultation.value.caseId
  return act((signal) => reanalyzeConsultation(caseId, signal))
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
    <h1 id="case-title">
      {{
        result
          ? judgementLabels[result.judgement]
          : consultation?.status === 'NEEDS_INFO'
            ? '반환 상담에 필요한 정보'
            : '보증금 반환 상담'
      }}
    </h1>

    <ResourceState
      :has-content="Boolean(consultation)"
      skeleton="consultation-question"
      :loading="loading"
      :error="loadError"
      back="/refunds"
      @retry="load()"
    />
    <div v-skeleton="loading" v-if="consultation && !loadError" class="case-content">
      <p v-if="pollError && consultation.status !== 'ANALYZING'" class="status-error" role="alert">
        최신 정보를 확인하지 못했어요. {{ pollError.message }}
        <button class="button button-secondary" type="button" @click="load({ silent: true })">
          다시 확인
        </button>
      </p>
      <!-- B-09 추가 질문 -->
      <form
        v-if="consultation.status === 'NEEDS_INFO' && question"
        :key="question.questionId"
        class="stack consultation-question"
        @submit.prevent="answerValue && answer(false)"
      >
        <div class="question-context">
          <span>{{ homeName(lease.homeCard) }} · 미반환 {{ won(lease.remaining) }}</span
          ><strong role="status">남은 질문 {{ consultation.pendingQuestionCount }}개</strong>
        </div>
        <h2 aria-live="polite">{{ question.text }}</h2>
        <p v-if="question.evidenceDocument" class="muted">
          확인할 서류: {{ question.evidenceDocument }}
        </p>
        <label v-if="question.answerType === 'DATE'" class="select-field">
          날짜
          <input
            v-model="answerValue"
            class="date-input"
            @click="openCalendar"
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
            @click="unknownRequested = true"
          >
            모름
          </button>
          <button
            class="button button-primary"
            type="submit"
            :disabled="submitting || !answerValue"
          >
            {{ consultation.pendingQuestionCount === 1 ? '결과 확인' : '다음' }}
          </button>
        </div>
      </form>
      <section v-if="unknownRequested" class="notice stack" aria-labelledby="unknown-title">
        <h2 id="unknown-title">모르는 정보는 확인할 수 있게 도와드려요</h2>
        <p>
          답을 추측하지 않아도 괜찮아요. {{ question?.text }}는 확인이 필요한 항목으로 남겨 둘게요.
        </p>
        <p v-if="question?.evidenceDocument">확인할 자료: {{ question.evidenceDocument }}</p>
        <div class="button-row">
          <button
            class="button button-secondary"
            type="button"
            :disabled="submitting"
            @click="unknownRequested = false"
          >
            답변 입력으로</button
          ><button
            class="button button-primary"
            type="button"
            :disabled="submitting"
            @click="answer(true)"
          >
            모름으로 계속
          </button>
        </div>
      </section>

      <section
        v-else-if="consultation.status === 'ANALYZING'"
        class="panel stack"
        role="status"
        aria-live="polite"
      >
        <h2>계약과 근거를 함께 확인하고 있어요</h2>
        <p class="muted">잠시만 기다려 주세요. 결과가 나오면 이 화면에 바로 보여 드려요.</p>
        <LoadingSkeleton layout="detail" :rows="4" label="상담 결과를 분석하고 있어요." />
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

      <section v-if="consultation.status === 'NEEDS_INFO' && !question" class="stack">
        <h2>저장된 정보를 확인했어요</h2>
        <p class="muted">현재 정보로 분석을 시작할 수 있어요.</p>
        <button
          class="button button-primary"
          type="button"
          :disabled="submitting"
          @click="reanalyze"
        >
          이 정보로 분석
        </button>
        <p v-if="actionError" class="status-error" role="alert">{{ actionError.message }}</p>
      </section>
      <p v-if="analysisStale" class="notice">
        상담 정보가 바뀌었어요. 계약 조건 또는 반환금이 달라졌다면 최신 정보로 다시 분석하세요.
      </p>
      <button
        v-if="analysisStale && consultation.status === 'COMPLETED'"
        class="button button-primary"
        type="button"
        :disabled="submitting"
        @click="reanalyze"
      >
        최신 정보로 다시 분석
      </button>
      <!-- B-10 결과 -->
      <template v-if="result && consultation.status !== 'ANALYZING'">
        <section class="result-head" aria-labelledby="judgement-title">
          <p class="muted">보증금 반환 상담 결과 · 분석 당시 기준</p>
          <h2 id="judgement-title" :class="'judgement judgement-' + result.judgement">
            {{ judgementLabels[result.judgement] }}
          </h2>
          <p>{{ result.summary }}</p>
          <dl class="detail-rows">
            <div>
              <dt>미반환 보증금</dt>
              <dd>{{ won(result.remaining) }}</dd>
            </div>
            <div>
              <dt>회수 예상액</dt>
              <dd>산정하지 않아요</dd>
            </div>
          </dl>
        </section>

        <section aria-labelledby="used-facts-title">
          <h2 id="used-facts-title">판단에 사용한 사실</h2>
          <dl class="detail-rows">
            <div
              v-for="fact in consultation.facts.filter((fact) =>
                result.usedFactKeys?.includes(fact.key),
              )"
              :key="fact.key"
            >
              <dt>{{ fact.label }}</dt>
              <dd>{{ factValue(fact) }}</dd>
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
          <h2 id="procedures-title">회수 절차와 준비 서류</h2>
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
          <h2 id="precedent-title">판례와 내 계약의 차이</h2>
          <ul class="plain-list">
            <li v-for="item in result.precedentComparisons" :key="item.citationId">
              {{ citationRefs([item.citationId]) }} {{ item.difference }}
            </li>
          </ul>
        </section>

        <section v-if="analysis.citations.length" aria-labelledby="citations-title">
          <h2 id="citations-title">관련 법령과 판례</h2>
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
          {{ displayDateTime(analysis.createdAt) }} 분석 · 입력 정보가 바뀌었다면 다시 분석해
          주세요.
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

      <div v-if="consultation.status !== 'ANALYZING'" class="flow-actions">
        <RouterLink
          :class="question ? 'button button-secondary' : 'button button-primary'"
          :to="{ name: 'consultation-chat', params: { caseId: consultation.caseId } }"
          >대화로 이어서 상담</RouterLink
        >
      </div>
      <RouterLink
        class="text-action"
        :to="{
          name: 'consultation-info',
          params: { leaseId: consultation.leaseId },
          query: { caseId: consultation.caseId },
        }"
        >저장한 상담 정보 확인·수정 →</RouterLink
      >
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
.question-context {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 8px;
  color: var(--muted);
  font-size: 14px;
}
.question-context strong {
  color: var(--primary-text);
}
.consultation-question {
  gap: 18px;
}
.consultation-question h2 {
  margin: 4px 0;
  word-break: keep-all;
}
.choice:has(:checked) {
  background: var(--primary-soft);
  color: var(--primary-text);
}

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
.date-input:enabled {
  cursor: pointer;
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
