<script setup>
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth.js'

const auth = useAuthStore()
const router = useRouter()
const pending = ref(false)

async function logout() {
  pending.value = true
  let reason
  try {
    await auth.logout()
  } catch {
    reason = 'logout-unconfirmed'
  }
  await router.replace({ name: 'login', query: { reason } })
}
</script>

<template>
  <section class="page page-account" aria-labelledby="logout-title">
    <p class="breadcrumb">
      <RouterLink :to="{ name: 'profile' }">내 프로필</RouterLink> / 로그아웃
    </p>
    <h1 id="logout-title">로그아웃</h1>
    <p class="muted page-intro">계정 관리</p>
    <div class="panel">
      <h2>로그아웃할까요?</h2>
      <p class="muted">저장하지 않은 변경 사항이 있으면 먼저 저장해 주세요.</p>
      <div class="button-row">
        <RouterLink class="button button-secondary" :to="{ name: 'profile' }"
          >계속 이용하기</RouterLink
        >
        <button class="button button-primary" type="button" :disabled="pending" @click="logout">
          로그아웃
        </button>
      </div>
      <p v-if="pending" class="visually-hidden" role="status">로그아웃 중이에요.</p>
    </div>
  </section>
</template>
