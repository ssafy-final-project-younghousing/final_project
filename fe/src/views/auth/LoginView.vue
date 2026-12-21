<script setup>
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { startKakaoLogin } from '../../auth/kakao.js'
import { safeRedirect } from '../../router/index.js'
import brandSymbol from '../../assets/brand-symbol.png'
import kakaoMark from '../../assets/kakao-mark.svg'
import { useAuthStore } from '../../stores/auth.js'

const route = useRoute()
const router = useRouter()
const pending = ref(false)
const auth = useAuthStore()
const developerEnabled = import.meta.env.DEV
async function developerLogin() {
  pending.value = true
  try {
    await auth.enterDeveloperMode()
    await router.replace(safeRedirect(router, route.query.redirect) || '/leases')
  } catch (error) {
    message.value = error.message
  } finally {
    pending.value = false
  }
}
const notices = {
  cancelled: '카카오 로그인이 취소됐어요. 다시 로그인할 수 있어요.',
  'logout-unconfirmed': '이 화면에서는 로그아웃됐지만 서버에서 로그아웃을 확인하지 못했어요.',
}
const message = ref(Object.hasOwn(notices, route.query.reason) ? notices[route.query.reason] : '')

function login() {
  if (import.meta.env.DEV) void auth.leaveDeveloperMode(false)
  const clientId = import.meta.env.VITE_KAKAO_REST_API_KEY?.trim()
  if (!clientId) {
    message.value = '카카오 로그인 설정이 없어 지금은 로그인할 수 없어요.'
    return
  }

  try {
    pending.value = true
    message.value = ''
    startKakaoLogin(clientId, safeRedirect(router, route.query.redirect))
  } catch {
    pending.value = false
    message.value = '카카오 로그인 페이지를 열 수 없어요. 브라우저 설정을 확인해 주세요.'
  }
}
</script>

<template>
  <section class="auth-panel" aria-labelledby="login-title">
    <img :src="brandSymbol" class="auth-symbol" alt="" width="64" height="64" />
    <div>
      <h1 id="login-title">나의 집, 안심의 시작</h1>
      <p class="auth-description">
        카카오로 시작하고 저장한 집과<br />내 계약을 이어서 관리하세요.
      </p>
    </div>
    <button class="kakao-button" type="button" :disabled="pending" @click="login">
      <img :src="kakaoMark" alt="" />
      카카오 로그인
    </button>
    <button
      v-if="developerEnabled"
      class="button button-secondary"
      type="button"
      :disabled="pending"
      @click="developerLogin"
    >
      개발자 모드로 시작
    </button>
    <p v-if="developerEnabled" class="muted">
      가상 로그인 · 집 카드와 계약 1개 · 실제 API 호출 없음
    </p>
    <p v-if="message" class="status-error" role="alert">{{ message }}</p>
    <p v-if="pending" class="visually-hidden" role="status">
      카카오 로그인 페이지로 이동 중이에요.
    </p>
    <RouterLink class="auth-browse" :to="{ name: 'home' }">로그인 없이 둘러보기</RouterLink>
  </section>
</template>

<style scoped>
.kakao-button {
  position: relative;
  width: min(100%, 320px);
  min-height: 52px;
  padding: 0 42px;
  border: 0;
  border-radius: 12px;
  background: #fee500;
  color: #000d;
}

.kakao-button img {
  position: absolute;
  inset-inline-start: 16px;
  top: 50%;
  transform: translateY(-50%);
}
</style>
