<script setup>
import { ref, computed } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import { useAuthStore } from '../../stores/auth.js'
import FormField from '../../components/common/FormField.vue'
import UnsavedChangesDialog from '../../components/common/UnsavedChangesDialog.vue'
import { fieldError } from '../../api/http.js'
const auth = useAuthStore(),
  router = useRouter()
const initial = ref(auth.user?.nickname || ''),
  nickname = ref(initial.value)
const pending = ref(false),
  error = ref(null)
const dirty = computed(() => nickname.value !== initial.value)
async function save() {
  if (pending.value) return
  pending.value = true
  error.value = null
  try {
    await auth.updateNickname(nickname.value.trim())
    initial.value = nickname.value
    await router.replace({ name: 'profile' })
  } catch (failure) {
    error.value = failure
  } finally {
    pending.value = false
  }
}
</script>
<template>
  <section class="page page-form">
    <p class="breadcrumb"><RouterLink :to="{ name: 'profile' }">이전</RouterLink></p>
    <h1>내 정보 수정</h1>
    <p class="page-intro muted">계정 정보와 지원 조건은 별도로 관리합니다.</p>
    <form class="stack" @submit.prevent="save">
      <FormField
        v-model="nickname"
        label="이름·닉네임"
        required
        maxlength="20"
        :disabled="pending"
        :error="fieldError(error, 'nickname')"
      />
      <dl class="detail-rows">
        <div>
          <dt>이메일</dt>
          <dd>{{ auth.user?.email || '카카오에서 제공하지 않은 정보예요' }}</dd>
        </div>
        <div>
          <dt>로그인 방법</dt>
          <dd>{{ auth.devUserId ? '로컬 개발 사용자' : '카카오 계정' }}</dd>
        </div>
      </dl>
      <p v-if="error" class="status-error" role="alert">{{ error.message }}</p>
      <div class="button-row">
        <RouterLink :to="{ name: 'profile' }" class="button button-secondary">취소</RouterLink
        ><button
          type="submit"
          class="button button-primary"
          :disabled="pending || !nickname.trim()"
        >
          내 정보 저장
        </button>
      </div>
    </form>
    <UnsavedChangesDialog :dirty="dirty" :pending="pending" />
  </section>
</template>
