<script setup>
import { onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { consumeKakaoAttempt, kakaoRedirectUri } from '../../auth/kakao.js'
import { safeRedirect } from '../../router/index.js'
import { useAuthStore } from '../../stores/auth.js'
import brandSymbol from '../../assets/brand-symbol.png'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const message = ref('')
const redirect = ref()

onMounted(async () => {
  const { code, state, error } = route.query
  const cleanCallback = { name: 'kakao-callback' }

  try {
    const attempt = consumeKakaoAttempt()
    const matches = typeof state === 'string' && attempt?.state === state
    if (matches) redirect.value = safeRedirect(router, attempt.redirect)

    if (error) {
      await router.replace({
        name: 'login',
        query: { reason: 'cancelled', redirect: redirect.value },
      })
      return
    }

    if (!matches || typeof code !== 'string' || !code) {
      if (!code && auth.status === 'authenticated') {
        await router.replace({ name: 'home' })
        return
      }
      await router.replace(cleanCallback)
      message.value = '로그인 요청을 확인할 수 없어요. 다시 로그인해 주세요.'
      return
    }

    const login = auth.login(code, kakaoRedirectUri())
    const [isNewUser] = await Promise.all([login, router.replace(cleanCallback)])
    if (router.currentRoute.value.name === 'kakao-callback') {
      await router.replace((!isNewUser && redirect.value) || { name: 'home' })
    }
  } catch (failure) {
    if (router.currentRoute.value.name !== 'kakao-callback') return
    await router.replace(cleanCallback)
    message.value =
      failure.status === 502
        ? `${failure.message} 잠시 후 다시 시도해 주세요.`
        : failure.status !== undefined
          ? failure.message
          : '로그인을 완료할 수 없어요. 다시 로그인해 주세요.'
  }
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
