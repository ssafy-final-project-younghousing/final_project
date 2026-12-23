<script setup>
import { presenting } from './session.js'
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../stores/auth.js'
const auth = useAuthStore()
const localEnabled = Boolean(import.meta.env.VITE_DEV_USER_ID)
const pending = ref(false)
const error = ref('')
async function enter(reset = false) {
  pending.value = true
  try {
    await auth.enterDeveloperMode({ reset })
    window.location.assign('/leases')
  } catch (failure) {
    error.value = failure.message
    pending.value = false
  }
}
async function exit() {
  pending.value = true
  error.value = ''
  try {
    await auth.leaveDeveloperMode()
    window.location.assign(auth.user ? (location.pathname.startsWith('/homes') || location.pathname.startsWith('/support') ? location.href : '/leases') : '/login')
  } catch (failure) {
    error.value = failure.message || '실제 API에 연결하지 못했어요.'
    pending.value = false
  }
}
</script>
<template>
  <span v-if="presenting" hidden class="presentation-frame"></span>
  <aside v-else class="developer-tools" aria-label="개발 모드 도구">
    <span>{{ auth.developerMode ? 'DEV · 브라우저 목 데이터' : 'DEV · 실제 API' }}</span>
    <button
      v-if="!auth.developerMode || !auth.user"
      type="button"
      :disabled="pending"
      @click="enter()"
    >
      개발자 모드로 시작
    </button>
    <template v-if="auth.developerMode">
      <RouterLink to="/leases/1">계약 상세</RouterLink>
      <RouterLink to="/consultations/1">상담 결과</RouterLink>
      <RouterLink to="/consultations/1/chat">상담 대화</RouterLink>
      <button type="button" :disabled="pending" @click="enter(true)">목 데이터 초기화</button>
      <button type="button" :disabled="pending" @click="exit">실제 API로 전환</button>
    </template>
    <button v-if="!auth.developerMode && !auth.user && localEnabled" type="button" :disabled="pending" @click="exit">로컬 API로 시작</button>
    <span v-if="error" role="alert">{{ error }}</span>
    <a class="talk-link" href="/presentation.html" target="_blank" rel="noopener" title="새 탭에서 열기">3분용 발표자료</a>
  </aside>
</template>
<style scoped>
.developer-tools {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 6px 14px;
  padding: 6px 16px;
  background: #f1f4ff;
  color: #3448b0;
  font-size: 12px;
  border-bottom: 1px dashed #c6d0f0;
}
.developer-tools button,
.developer-tools a {
  min-height: 32px;
  padding: 4px 8px;
  color: inherit;
  font: inherit;
  background: white;
  border: 1px solid #d8dff5;
  border-radius: 8px;
  text-decoration: none;
}
.developer-tools .talk-link {background:#304bd8;color:white;font-weight:700;display:inline-flex;align-items:center;padding-inline:14px}
:global(body:has(.presentation-frame) #__vue-devtools-container__) {display:none!important}
</style>
