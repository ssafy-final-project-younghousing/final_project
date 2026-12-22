<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { consumeKakaoAttempt } from '../../auth/kakao.js'
import { safeRedirect } from '../../router/index.js'
import { useAuthStore } from '../../stores/auth.js'
import brandSymbol from '../../assets/brand-symbol.png'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const message = ref('')
const redirect = ref()

onMounted(async () => {
  const attempt = consumeKakaoAttempt()
  if (route.query.reason === 'cancelled') {
    await router.replace({ name: 'login', query: { reason: 'cancelled' } })
    return
  }
  if (!attempt || attempt.state !== route.query.state || auth.status !== 'authenticated') {
    message.value = '로그인 요청을 확인할 수 없어요. 다시 로그인해 주세요.'
    return
  }
  redirect.value = safeRedirect(router, attempt.redirect)
  if (auth.user?.nickname === '사용자') {
    await router.replace({ name: 'profile-edit', query: { setup: '1', redirect: redirect.value } })
    return
  }
  await router.replace(redirect.value || { name: 'home' })
})
</script>

<template>
  <section class="auth-panel" aria-labelledby="callback-title">
    <img :src="brandSymbol" class="auth-symbol" alt="" width="64" height="64" />
    <h1 id="callback-title">{{ message ? '카카오 로그인 실패' : '카카오 로그인' }}</h1>
    <p v-if="message" class="status-error" role="alert">{{ message }}</p>
    <p v-else class="auth-description" role="status" aria-live="polite">
      로그인 정보를 확인하고 있어요.
    </p>
    <RouterLink
      v-if="message"
      class="button button-primary"
      :to="{ name: 'login', query: { redirect } }"
      >다시 로그인</RouterLink
    >
  </section>
</template>
