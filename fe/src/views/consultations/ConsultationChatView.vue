<script setup>
import LoadingSkeleton from '../../components/common/LoadingSkeleton.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, nextTick, onScopeDispose, ref, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import {
  getConsultation,
  sendConsultationMessage,
  listConsultationMessages,
} from '../../api/consultations.js'
import { useConsultationChatStore } from '../../stores/consultationChat.js'
import { getLease } from '../../api/leases.js'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { homeName, won } from '../../utils/lease.js'
const route = useRoute()
const chatStore = useConsultationChatStore()
const resource = useResource(
  async (id, signal) => {
    const consultation = await getConsultation(id, signal)
    const lease = await getLease(consultation.leaseId, signal)
    const history = await listConsultationMessages(id, {}, signal)
    return { consultation, lease, history }
  },
  () => route.params.caseId,
)
const consultation = computed(() => resource.data.value?.consultation)
const lease = computed(() => resource.data.value?.lease)
const messages = ref([]),
  question = ref(''),
  busy = ref(false),
  failure = ref(null),
  log = ref(null),
  olderCursor = ref(null),
  loadingOlder = ref(false),
  historyFailure = ref(null)
let controller, historyController
const currentResult = computed(() => {
  const data = consultation.value
  const analysis = data?.analysis
  if (
    data?.status !== 'COMPLETED' ||
    !analysis?.result ||
    analysis.caseRevision !== data.revision ||
    analysis.leaseVersionId !== lease.value?.currentTerms.leaseVersionId ||
    analysis.result.remaining !== lease.value?.remaining
  )
    return null
  return analysis.result
})
const check = computed(() => currentResult.value?.pendingChecks?.[0])
const procedure = computed(() => currentResult.value?.procedures?.[0])
const prompts = computed(() => [
  check.value
    ? '제 계약에서 먼저 확인할 정보와 서류는 무엇인가요?'
    : '어떤 서류를 준비해야 하나요?',
  procedure.value
    ? procedure.value.title + ' 절차를 제 상황에 맞게 설명해 주세요.'
    : '지금 할 수 있는 다음 행동은 무엇인가요?',
])
const opening = computed(() => {
  if (consultation.value?.question) return consultation.value.question.text
  if (check.value) return '앞선 분석에서 확인이 필요한 부분이 있어요. ' + check.value.description
  if (procedure.value) return procedure.value.title + ' · ' + procedure.value.description
  return (
    currentResult.value?.summary || '저장한 계약과 상담 정보를 바탕으로 궁금한 점을 물어보세요.'
  )
})
watch(
  () => route.params.caseId,
  () => {
    controller?.abort()
    historyController?.abort()
    loadingOlder.value = false
    historyFailure.value = null
    olderCursor.value = null
    messages.value = []
    failure.value = null
    busy.value = false
    question.value = ''
  },
)
watch(
  () => resource.data.value,
  (value) => {
    if (value) {
      const cached = chatStore.messagesFor(value.consultation, value.lease)
      cached.splice(0, cached.length, ...flatten(value.history?.items || []))
      messages.value = cached
      olderCursor.value = value.history?.nextBeforeId || null
    }
  },
)
onScopeDispose(() => {
  controller?.abort()
  historyController?.abort()
})
function flatten(items) {
  return items.flatMap((item) => [
    { role: 'user', text: item.question },
    { role: 'assistant', text: item.answer, citations: item.citations },
  ])
}
async function loadOlder() {
  if (loadingOlder.value || !olderCursor.value) return
  const caseId = consultation.value.caseId
  const contextVersion = resource.data.value.history?.contextVersion
  const active = new AbortController()
  historyController = active
  loadingOlder.value = true
  historyFailure.value = null
  try {
    const page = await listConsultationMessages(
      caseId,
      { beforeId: olderCursor.value },
      active.signal,
    )
    if (active.signal.aborted || String(route.params.caseId) !== String(caseId)) return
    if (page.contextVersion !== contextVersion) {
      await reloadConversation()
      return
    }
    messages.value.unshift(...flatten(page.items))
    olderCursor.value = page.nextBeforeId
  } catch (error) {
    if (!active.signal.aborted) historyFailure.value = error.message
  } finally {
    if (!active.signal.aborted) loadingOlder.value = false
  }
}
async function reloadConversation() {
  controller?.abort()
  historyController?.abort()
  busy.value = false
  loadingOlder.value = false
  failure.value = null
  historyFailure.value = null
  await resource.reload()
}
function onComposerKeydown(event) {
  if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
    event.preventDefault()
    void send()
  }
}
async function scrollEnd() {
  await nextTick()
  log.value?.lastElementChild?.scrollIntoView({ block: 'nearest', behavior: 'smooth' })
}
async function send(text = question.value, retry = false) {
  const value = text.trim()
  if (busy.value || value.length < 2 || value.length > 1000 || !consultation.value) return
  const active = new AbortController()
  controller = active
  const signal = AbortSignal.any([active.signal, AbortSignal.timeout(90000)])
  busy.value = true
  const retryKey = failure.value?.requestKey
  failure.value = null
  const history = messages.value
    .filter((message) => !message.failed)
    .slice(-6)
    .map((message) => ({ role: message.role.toUpperCase(), content: message.text.slice(0, 2000) }))
  const requestKey = retry ? retryKey || crypto.randomUUID() : crypto.randomUUID()
  if (!retry) messages.value.push({ role: 'user', text: value })
  question.value = ''
  void scrollEnd()
  try {
    const response = await sendConsultationMessage(
      consultation.value.caseId,
      value,
      signal,
      history,
      requestKey,
    )
    if (!signal.aborted) {
      const previous = messages.value.at(-1)
      if (previous?.role === 'user') previous.failed = false
      messages.value.push({
        role: 'assistant',
        text: response.answer,
        citations: response.citations,
      })
      void scrollEnd()
    }
  } catch (error) {
    const previous = messages.value.at(-1)
    if (!active.signal.aborted && previous?.role === 'user') previous.failed = true
    if (!active.signal.aborted)
      failure.value = {
        question: value,
        requestKey,
        contextChanged: error.status === 409,
        message: signal.aborted
          ? '답변이 늦어지고 있어요. 잠시 후 다시 보내 주세요.'
          : error.message,
      }
  } finally {
    if (!active.signal.aborted) busy.value = false
  }
}
</script>
<template>
  <section class="page page-chat">
    <p class="breadcrumb">
      <RouterLink :to="{ name: 'consultation-case', params: { caseId: route.params.caseId } }"
        >이전</RouterLink
      >
    </p>
    <ResourceState
      :has-content="Boolean(resource.data.value)"
      skeleton="chat"
      :loading="resource.loading.value"
      :error="resource.error.value"
      back="/refunds"
      @retry="resource.reload"
    />
    <div
      v-skeleton="resource.loading.value"
      v-if="resource.data.value && !resource.error.value"
      class="chat-layout"
    >
      <aside class="chat-context stack">
        <h2>내 계약과 함께<br />이어서 상담해요</h2>
        <RouterLink :to="{ name: 'lease-detail', params: { leaseId: lease.leaseId } }">
          {{ homeName(lease.homeCard) }}<br />내 계약 보기 →
        </RouterLink>
        <dl>
          <dt class="muted">미반환 보증금</dt>
          <dd class="chat-amount">{{ won(lease.remaining) }}</dd>
        </dl>
        <p>계약 종료일 {{ lease.currentTerms.endDate }}</p>
        <RouterLink v-if="currentResult" :to="'/consultations/' + consultation.caseId"
          >분석 결과 다시 보기 →</RouterLink
        >
        <p class="muted">질문으로 계약 정보를 바꾸지 않아요. 달라진 정보는 아래에서 수정하세요.</p>
        <RouterLink
          :to="{
            name: 'consultation-info',
            params: { leaseId: lease.leaseId },
            query: { caseId: consultation.caseId },
          }"
          >정보 수정 →</RouterLink
        >
      </aside>
      <div class="chat-main">
        <div class="chat-heading">
          <h1>보증금 반환 상담</h1>
          <p class="muted">
            {{
              currentResult
                ? '계약 정보와 앞서 답한 내용, 분석 결과를 바탕으로 이어서 상담해요.'
                : '저장한 계약과 상담 정보를 바탕으로 답해요.'
            }}
          </p>
          <RouterLink
            class="mobile-context-link"
            :to="{
              name: 'consultation-info',
              params: { leaseId: lease.leaseId },
              query: { caseId: consultation.caseId },
            }"
            >{{ homeName(lease.homeCard) }} · 미반환 {{ won(lease.remaining) }} · 정보
            수정</RouterLink
          >
        </div>
        <div ref="log" class="chat-messages" role="log" aria-live="polite" aria-label="상담 대화">
          <button
            v-if="olderCursor"
            type="button"
            class="housing-text-action"
            :disabled="loadingOlder"
            @click="loadOlder"
          >
            이전 대화 보기
          </button>
          <LoadingSkeleton
            v-if="loadingOlder"
            layout="answer"
            label="이전 대화를 불러오고 있어요."
          />
          <p v-if="historyFailure" role="alert" class="chat-error">{{ historyFailure }}</p>
          <article class="chat-message assistant">
            <small>주거안심 AI</small>
            <p>{{ opening }}</p>
            <p v-if="check?.evidenceDocument">확인할 서류 · {{ check.evidenceDocument }}</p>
            <p v-else-if="!check && procedure?.documents?.length">
              준비 서류 · {{ procedure.documents.join(', ') }}
            </p>
          </article>
          <article
            v-for="(message, index) in messages"
            :key="index"
            class="chat-message"
            :class="message.role"
          >
            <small v-if="message.role === 'assistant'">주거안심 AI</small>
            <p>{{ message.text }}</p>
            <details v-if="message.citations?.length" class="message-citations">
              <summary>답변 근거</summary>
              <div v-for="citation in message.citations" :key="citation.citationId">
                <blockquote>{{ citation.quotedText }}</blockquote>
                <a :href="citation.sourceUrl" target="_blank" rel="noopener noreferrer"
                  >{{ citation.title }} · 원문</a
                >
              </div>
            </details>
          </article>
          <LoadingSkeleton v-if="busy" layout="answer" label="계약과 근거를 확인하고 있어요." />
          <div v-if="failure" role="alert" class="chat-error">
            <p>{{ failure.message }}</p>
            <button
              v-if="failure.contextChanged"
              class="housing-text-action"
              type="button"
              @click="reloadConversation"
            >
              최신 상담 불러오기
            </button>
            <button
              v-else
              class="housing-text-action"
              type="button"
              @click="send(failure.question, true)"
            >
              다시 보내기
            </button>
          </div>
        </div>
        <div class="chat-composer">
          <div class="suggested-questions">
            <button
              v-for="prompt in prompts"
              :key="prompt"
              type="button"
              :disabled="busy"
              @click="send(prompt)"
            >
              {{ prompt }}
            </button>
          </div>
          <form class="chat-input" @submit.prevent="send()">
            <label class="visually-hidden" for="consultation-question">궁금한 내용</label
            ><textarea
              id="consultation-question"
              v-model="question"
              rows="1"
              maxlength="1000"
              placeholder="궁금한 내용을 입력하세요"
              :disabled="busy"
              @keydown="onComposerKeydown"
            /><button
              class="button button-primary"
              type="submit"
              :disabled="busy || question.trim().length < 2"
            >
              보내기
            </button>
          </form>
          <small class="muted"
            >답변은 정보 정리를 돕는 안내예요. 법률 판단은 원문과 전문가에게 확인하세요.</small
          >
        </div>
      </div>
    </div>
  </section>
</template>
<style scoped>
.page-chat {
  max-width: 1120px;
}
.chat-layout {
  display: grid;
  grid-template-columns: 240px minmax(0, 1fr);
  gap: 40px;
}
.chat-context {
  align-self: start;
  padding: 24px;
  border-radius: 20px;
  background: var(--primary-soft);
}
.chat-context p,
.chat-context dt {
  font-size: 13px;
}
.chat-amount {
  font-size: 28px;
  font-weight: 700;
  margin-top: 10px;
  overflow-wrap: anywhere;
}
.chat-main {
  display: flex;
  min-width: 0;
  min-height: 660px;
  flex-direction: column;
}
.chat-heading {
  min-width: 0;
  overflow-wrap: anywhere;
}
.chat-heading p {
  margin-top: 7px;
}
.chat-messages {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 28px;
  padding: 32px 0;
  flex: 1;
}
.chat-message {
  max-width: 100%;
  min-width: 0;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}
.chat-message small {
  display: block;
  color: var(--muted);
  margin-bottom: 10px;
}
.chat-message p {
  padding: 14px 16px;
  border-radius: 16px 16px 16px 4px;
  background: var(--primary-soft);
}
.chat-message.user {
  align-self: flex-end;
  max-width: 80%;
}
.chat-message.user p {
  color: white;
  background: var(--primary);
  border-radius: 16px 16px 4px 16px;
}
.chat-composer {
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  min-width: 0;
  max-width: 100%;
  gap: 10px;
  background: var(--surface);
  padding-top: 12px;
}
.suggested-questions {
  display: flex;
  min-width: 0;
  max-width: 100%;
  gap: 8px;
  flex-wrap: wrap;
}
.suggested-questions button {
  min-height: 44px;
  padding: 8px 12px;
  border: 1px solid var(--border);
  border-radius: 10px;
  background: var(--surface);
  font-size: 13px;
  text-align: left;
}
.chat-input {
  display: flex;
  gap: 10px;
  align-items: end;
  border: 1px solid var(--border);
  border-radius: 14px;
  padding: 8px;
}
.chat-input textarea {
  flex: 1;
  min-width: 0;
  min-height: 42px;
  max-height: 120px;
  resize: vertical;
  padding: 10px;
  border: 0;
  background: transparent;
}
.chat-input .button {
  flex: none;
  min-height: 44px;
  padding-inline: 16px;
}
.chat-composer > small {
  font-size: 12px;
}
.mobile-context-link {
  display: none;
}
.message-citations {
  margin-top: 12px;
  font-size: 13px;
}
.message-citations blockquote {
  margin: 10px 0;
  padding-left: 12px;
  border-left: 2px solid var(--border);
}
.chat-error {
  color: var(--danger);
}
@media (max-width: 720px) {
  .chat-layout {
    display: block;
  }
  .chat-context {
    display: none;
  }
  .chat-main {
    min-height: 60vh;
  }
  .chat-heading h1 {
    font-size: 24px;
  }
  .mobile-context-link {
    display: block;
    margin-top: 14px;
    font-size: 13px;
  }
  .chat-message {
    scroll-margin-bottom: 260px;
  }
  .chat-messages {
    padding-bottom: 260px;
  }
  .chat-composer {
    position: fixed;
    inset: auto 0 0;
    padding: 12px 16px calc(12px + env(safe-area-inset-bottom, 0px));
    z-index: 19;
    border-top: 1px solid var(--border);
  }
  .suggested-questions {
    flex-wrap: nowrap;
    overflow-x: auto;
  }
  .suggested-questions button {
    flex: none;
  }
}
@media (prefers-reduced-motion: reduce) {
  .chat-messages {
    scroll-behavior: auto;
  }
}
</style>
