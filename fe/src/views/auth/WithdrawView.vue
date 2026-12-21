<script setup>
import { ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth.js'
const auth = useAuthStore(),
  router = useRouter()
const agreed = ref(false),
  pending = ref(false),
  error = ref(null)
async function withdraw() {
  if (!agreed.value || pending.value) return
  pending.value = true
  error.value = null
  try {
    await auth.withdrawAccount()
    await router.replace({ name: 'home' })
  } catch (failure) {
    error.value = failure
  } finally {
    pending.value = false
  }
}
</script>
<template>
  <section class="page page-account">
    <p class="breadcrumb"><RouterLink :to="{ name: 'profile' }">이전</RouterLink></p>
    <h1>회원탈퇴</h1>
    <p class="page-intro muted">계정 관리</p>
    <form class="stack" @submit.prevent="withdraw">
      <h2>회원탈퇴를 진행할까요?</h2>
      <p class="muted">
        탈퇴하면 계정의 개인정보와 등록한 계약을 더 이상 조회할 수 없어요. 같은 카카오 계정으로 다시
        가입하면 새 회원으로 시작해요.
      </p>
      <RouterLink :to="{ name: 'leases' }">탈퇴 전 내 계약·반환 기록 확인하기</RouterLink>
      <label class="agreement"
        ><input v-model="agreed" type="checkbox" required :disabled="pending" />안내 내용을
        확인했으며 회원탈퇴에 동의합니다.</label
      >
      <p v-if="error" class="status-error" role="alert">{{ error.message }}</p>
      <div class="button-row">
        <RouterLink :to="{ name: 'profile' }" class="button button-secondary">취소</RouterLink
        ><button type="submit" class="button button-danger" :disabled="!agreed || pending">
          {{ pending ? '처리 중…' : '회원탈퇴' }}
        </button>
      </div>
    </form>
  </section>
</template>
