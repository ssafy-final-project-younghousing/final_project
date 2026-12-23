<script setup>
import { citationLabel } from '../../utils/supportQuestion.js'
import LoadingSkeleton from '../common/LoadingSkeleton.vue'
import { ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth.js'
import { safeExternalUrl } from '../../utils/housing.js'
import AiAdvisorAvatar from './AiAdvisorAvatar.vue'

const props = defineProps({
  contextId: String,
  hideBriefing: Boolean,
  policyTitle: { type: String, default: '' },
  busy: { type: Boolean, default: false },
  answer: { type: Object, default: null },
  error: { type: [Object, Error, String], default: null },
})
const emit = defineEmits(['ask', 'briefing'])

const router = useRouter()
const auth = useAuthStore()
const open = ref(false)
const input = ref('')
const lastQuestion = ref('')

watch(() => props.contextId, () => { lastQuestion.value = input.value = '' })
const suggestions = [
  { label: '어떤 서류가 필요한가요?', desc: '신청 전 챙겨야 할 필수 서류 확인' },
  { label: '신청 방법을 알려주세요', desc: '온라인·방문 신청 절차 안내' },
  { label: '지원 한도와 금리·조건을 요약해 주세요', desc: '핵심 혜택과 지원 기준 요약' },
]

function submitQuestion(text) {
  const trimmed = (text ?? input.value).trim()
  if (props.busy || trimmed.length < 2) return
  lastQuestion.value = trimmed
  input.value = ''
  emit('ask', trimmed)
}

function submitBriefing() {
  if (props.busy) return
  lastQuestion.value = '내 조건으로 신청 가능할지 브리핑해 주세요'
  emit('briefing')
}
</script>

<template>
  <!-- 우측 하단 원형 플로팅 캐릭터 버튼 (글자 없이 인터랙티브하게) -->
  <transition name="fab-pop">
    <button
      v-if="!open"
      type="button"
      class="ai-fab"
      aria-label="주거안심 AI 비서 열기"
      @click="open = true"
    >
      <AiAdvisorAvatar :size="56" thinking />
    </button>
  </transition>

  <!-- 우측 슬라이드 드로어 (초록초록 민트 테마 + 부드러운 슬라이드) -->
  <transition name="drawer-slide">
    <div v-if="open" class="ai-backdrop" @click.self="open = false">
      <aside class="ai-drawer" role="dialog" aria-label="주거안심 AI 비서">
        <header class="ai-drawer-head">
          <button
            type="button"
            class="ai-close"
            aria-label="닫기"
            @click="open = false"
          >
            ✕
          </button>
          <span v-if="policyTitle" class="ai-context-pill">{{ policyTitle }}</span>
        </header>

        <div class="ai-drawer-body">
          <div class="ai-hero">
            <div class="ai-brand-row">
              <AiAdvisorAvatar :size="36" :thinking="busy" />
              <span class="ai-brand-name">주거안심 <strong>AI</strong></span>
            </div>
            <h2>무엇을 도와드릴까요?</h2>
          </div>

          <slot />
          <!-- 추천 질문 리스트 (아래→위 순차 등장) -->
          <div v-if="!lastQuestion && !busy" class="ai-suggestions">
            <button
              type="button"
              v-if="!contextId && !props.hideBriefing" class="ai-suggest-row highlight"
              style="--stagger: 0"
              @click="submitBriefing"
            >
              <strong>내 조건으로 신청 가능할까?</strong>
              <span>설문 조건과 정책 원문을 자동 대조해 드려요</span>
            </button>
            <button
              v-for="(item, idx) in suggestions"
              :key="item.label"
              type="button"
              class="ai-suggest-row"
              :style="{ '--stagger': idx + 1 }"
              @click="submitQuestion(item.label)"
            >
              <strong>{{ item.label }}</strong>
              <span>{{ item.desc }}</span>
            </button>
          </div>

          <!-- 대화 영역 -->
          <div v-if="lastQuestion" class="ai-chat-flow">
            <div class="ai-bubble user">{{ lastQuestion }}</div>
            <LoadingSkeleton v-if="busy" layout="answer" label="정책 원문을 꼼꼼히 확인하고 있어요." />
            <div v-else-if="error" class="ai-bubble bot error">
              <p>{{ error.message || '답변을 불러오지 못했어요.' }}</p>
              <button
                v-if="!auth.user"
                type="button"
                class="button button-primary ai-login-btn"
                @click="router.push({ name: 'login' })"
              >
                로그인하고 AI 비서 쓰기
              </button>
            </div>
            <div v-else-if="answer" class="ai-bubble bot">
              <p v-if="answer.disclaimer">{{ answer.disclaimer }}</p>
              <p class="ai-answer-text">{{ answer.answer }}</p>
              <div v-if="answer.citations?.length" class="ai-citations">
                <a
                  v-for="c in answer.citations"
                  :key="c.resourceId"
                  v-show="safeExternalUrl(c.sourceUrl)"
                  :href="safeExternalUrl(c.sourceUrl)"
                  target="_blank"
                  rel="noopener noreferrer"
                >
                  {{ citationLabel(c.sectionLabel) }} ↗
                </a>
              </div>
            </div>
          </div>
        </div>

        <form class="ai-drawer-input" @submit.prevent="submitQuestion()">
          <input
            v-model="input"
            type="text"
            maxlength="500"
            placeholder="메시지를 입력해주세요"
            aria-label="AI 비서에게 질문 입력"
          />
          <button
            type="submit"
            class="ai-send-btn"
            :disabled="busy || input.trim().length < 2"
            aria-label="보내기"
          >
            ➤
          </button>
        </form>
      </aside>
    </div>
  </transition>
</template>

<style scoped>
.ai-fab {
  position: fixed;
  right: 28px;
  bottom: 28px;
  z-index: 40;
  display: grid;
  place-items: center;
  width: 64px;
  height: 64px;
  padding: 0;
  border: 2px solid #c9eee1;
  border-radius: 50%;
  background: #ffffff;
  box-shadow: 0 10px 28px rgba(30, 142, 110, 0.22);
  transition:
    transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1),
    box-shadow 0.22s ease;
}
.ai-fab:hover {
  transform: translateY(-4px) scale(1.07);
  box-shadow: 0 16px 36px rgba(30, 142, 110, 0.3);
}
.ai-fab:active {
  transform: scale(0.95);
}

.ai-backdrop {
  position: fixed;
  inset: 0;
  z-index: 60;
  background: rgba(15, 23, 42, 0.24);
  backdrop-filter: blur(2px);
  display: flex;
  justify-content: flex-end;
}
.ai-drawer {
  display: flex;
  flex-direction: column;
  width: min(100%, 420px);
  height: 100%;
  background:
    radial-gradient(circle at 82% 14%, rgba(167, 240, 214, 0.62) 0%, transparent 50%),
    radial-gradient(circle at 15% 42%, rgba(209, 247, 234, 0.55) 0%, transparent 48%),
    #f9fdfb;
  box-shadow: -8px 0 36px rgba(16, 78, 60, 0.14);
}
.ai-drawer-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 18px 20px 10px;
}
.ai-close {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border: 1px solid #d2ece3;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.92);
  font-size: 15px;
  color: #1c5c4b;
  transition:
    transform 0.2s ease,
    background-color 0.15s ease;
}
.ai-close:hover {
  background: #eaf8f3;
  transform: rotate(90deg);
}
.ai-context-pill {
  max-width: 260px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  padding: 5px 12px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.85);
  border: 1px solid #e2e8f0;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--muted);
}
.ai-drawer-body {
  flex: 1;
  overflow-y: auto;
  padding: 20px 24px;
  display: grid;
  align-content: start;
  gap: 22px;
}
.ai-hero {
  display: grid;
  gap: 10px;
}
.ai-brand-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.ai-brand-name {
  font-size: 15px;
  color: var(--muted);
}
.ai-brand-name strong {
  color: #1e7d63;
}
.ai-hero h2 {
  font-size: 24px;
  letter-spacing: -0.025em;
}
.ai-suggestions {
  display: grid;
  gap: 10px;
}
.ai-suggest-row {
  display: grid;
  gap: 3px;
  padding: 14px 16px;
  border: 1px solid rgba(226, 232, 240, 0.85);
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.82);
  text-align: left;
  opacity: 0;
  animation: suggest-rise 0.42s cubic-bezier(0.22, 1, 0.36, 1) forwards;
  animation-delay: calc(var(--stagger, 0) * 85ms + 120ms);
  transition:
    background-color 0.15s ease,
    border-color 0.15s ease,
    transform 0.14s ease;
}
@keyframes suggest-rise {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}
.ai-suggest-row:hover {
  background: #ffffff;
  border-color: #a8decb;
  transform: translateY(-1px);
}
.ai-suggest-row.highlight strong {
  color: #196b54;
}
.ai-suggest-row strong {
  font-size: 15px;
  color: var(--text);
}
.ai-suggest-row span {
  font-size: 13px;
  color: var(--muted);
}
.ai-chat-flow {
  display: grid;
  gap: 12px;
}
.ai-bubble {
  padding: 14px 16px;
  border-radius: 18px;
  font-size: 14.5px;
  line-height: 1.6;
}
.ai-bubble.user {
  justify-self: end;
  max-width: 85%;
  background: #1e8e6e;
  color: #ffffff;
  border-bottom-right-radius: 6px;
}
.ai-bubble.bot {
  justify-self: start;
  width: 100%;
  background: rgba(255, 255, 255, 0.94);
  border: 1px solid #d5ece4;
  border-bottom-left-radius: 6px;
}
.ai-bubble.bot.error {
  border-color: #f4c7c3;
  color: var(--danger);
}
.ai-login-btn {
  margin-top: 10px;
  width: 100%;
  min-height: 44px;
  background: #1e8e6e;
}
.ai-login-btn:hover:not(:disabled) {
  background: #17755a;
}
.ai-answer-text {
  white-space: pre-line;
}
.ai-citations {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 10px;
  font-size: 12.5px;
}
.ai-drawer-input {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 12px 18px 20px;
  padding: 6px 8px 6px 16px;
  border: 1px solid #cde9df;
  border-radius: 999px;
  background: #ffffff;
  box-shadow: 0 4px 16px rgba(16, 78, 60, 0.07);
}
.ai-drawer-input input {
  flex: 1;
  min-width: 0;
  border: 0;
  background: transparent;
  font-size: 14.5px;
  outline: none;
}
.ai-send-btn {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border: 0;
  border-radius: 50%;
  background: #1e8e6e;
  color: #ffffff;
  font-size: 15px;
  transition: background-color 0.15s ease;
}
.ai-send-btn:hover:not(:disabled) {
  background: #17755a;
}

.fab-pop-enter-active,
.fab-pop-leave-active {
  transition:
    opacity 0.2s ease,
    transform 0.22s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.fab-pop-enter-from,
.fab-pop-leave-to {
  opacity: 0;
  transform: scale(0.75);
}

.drawer-slide-enter-active,
.drawer-slide-leave-active {
  transition: opacity 0.24s ease;
}
.drawer-slide-enter-active .ai-drawer,
.drawer-slide-leave-active .ai-drawer {
  transition: transform 0.28s cubic-bezier(0.22, 1, 0.36, 1);
}
.drawer-slide-enter-from,
.drawer-slide-leave-to {
  opacity: 0;
}
.drawer-slide-enter-from .ai-drawer,
.drawer-slide-leave-to .ai-drawer {
  transform: translateX(100%);
}

@media (max-width: 720px) {
  .ai-fab {
    right: 16px;
    bottom: 88px;
  }
}
</style>
