<script setup>
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { getLease } from '../../api/leases.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { consultationDemoEnabled, startDemoCase } from '../../consultations/demo.js'
import { useAuthStore } from '../../stores/auth.js'
import { displayDate, homeName, won } from '../../utils/lease.js'

const auth = useAuthStore()
const route = useRoute()
const router = useRouter()
const movedOutOn = ref('')
const registry = ref('')
const guarantee = ref('')
const starting = ref(false)
const {
  data: lease,
  loading,
  error,
  reload,
} = useResource(
  (id, signal) => (consultationDemoEnabled ? getLease(id, signal) : null),
  () => route.params.leaseId,
)

function start() {
  if (starting.value) return
  starting.value = true
  const caseId = startDemoCase({
    leaseId: lease.value.leaseId,
    remaining: lease.value.remaining,
    movedOutOn: movedOutOn.value,
    sessionVersion: auth.sessionVersion,
    requiresAnswer: registry.value === 'UNKNOWN' || guarantee.value === 'UNKNOWN',
    failOnce: route.query.demo === 'retry',
  })
  if (caseId) void router.replace({ name: 'consultation-case', params: { caseId } })
}
</script>

<template>
  <section class="page page-form" aria-labelledby="consultation-title">
    <p class="breadcrumb">
      <RouterLink :to="{ name: 'lease-detail', params: { leaseId: route.params.leaseId } }"
        >내 계약 상세</RouterLink
      >
    </p>
    <h1 id="consultation-title">보증금 반환 상담을 시작해요</h1>
    <p v-if="!consultationDemoEnabled" class="muted page-intro">
      보증금 반환 상담을 준비 중이에요.
    </p>
    <template v-else>
      <p class="notice page-intro">
        개발용 예시 화면입니다. 입력값은 실제 상담 서버로 전송되지 않아요.
      </p>
      <ResourceState
        v-if="loading || error"
        :loading="loading"
        :error="error"
        back="/refunds"
        @retry="reload"
      />
      <form v-else class="stack" @submit.prevent="start">
        <section class="panel">
          <h2>저장된 계약 정보</h2>
          <p class="muted">{{ homeName(lease.homeCard) }}</p>
          <dl class="detail-rows">
            <div>
              <dt>계약 종료일</dt>
              <dd>{{ displayDate(lease.currentTerms.endDate) }}</dd>
            </div>
            <div>
              <dt>보증금</dt>
              <dd>{{ won(lease.currentTerms.deposit) }}</dd>
            </div>
            <div>
              <dt>미반환액</dt>
              <dd>{{ won(lease.remaining) }}</dd>
            </div>
          </dl>
        </section>
        <FormField v-model="movedOutOn" label="퇴거일" type="date" required />
        <div class="form-columns">
          <label class="select-field">
            등기 권리
            <select v-model="registry" required>
              <option disabled value="">선택해 주세요</option>
              <option value="KNOWN">확인했어요</option>
              <option value="UNKNOWN">모름</option>
            </select>
          </label>
          <label class="select-field">
            보증 가입
            <select v-model="guarantee" required>
              <option disabled value="">선택해 주세요</option>
              <option value="YES">가입했어요</option>
              <option value="NO">가입하지 않았어요</option>
              <option value="UNKNOWN">모름</option>
            </select>
          </label>
        </div>
        <button class="button button-primary" type="submit" :disabled="starting">상담 시작</button>
      </form>
    </template>
  </section>
</template>
