<script setup>
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { startConsultation } from '../../api/consultations.js'
import { fieldError } from '../../api/http.js'
import { getLease } from '../../api/leases.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDate, homeName, won } from '../../utils/lease.js'

const route = useRoute()
const router = useRouter()
const moveOutDate = ref('')
const seniorRights = ref('')
const depositInsurance = ref('')
const starting = ref(false)
const startError = ref(null)
const { data: lease, loading, error, reload } = useResource(getLease, () => route.params.leaseId)

async function start() {
  if (starting.value) return
  starting.value = true
  startError.value = null
  try {
    // 고르지 않은 항목은 보내지 않는다. 서버가 추가 질문으로 다시 묻는다.
    const body = { moveOutDate: moveOutDate.value }
    if (seniorRights.value) body.seniorRights = seniorRights.value
    if (depositInsurance.value) body.depositInsurance = depositInsurance.value
    const created = await startConsultation(lease.value.leaseId, body)
    await router.replace({ name: 'consultation-case', params: { caseId: created.caseId } })
  } catch (failure) {
    startError.value = failure
  } finally {
    starting.value = false
  }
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
    <p class="muted page-intro">
      저장된 계약·반환·입주 체크 정보는 자동으로 채워져요. 모르는 항목은 비워 두면 다음 단계에서
      다시 물어볼게요.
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
      <FormField
        v-model="moveOutDate"
        label="퇴거일 (예정일 포함)"
        type="date"
        required
        :disabled="starting"
        :error="fieldError(startError, 'moveOutDate')"
      />
      <div class="form-columns">
        <label class="select-field">
          등기상 선순위 권리 (근저당 등)
          <select v-model="seniorRights" :disabled="starting">
            <option value="">나중에 답할게요</option>
            <option value="NONE">없어요</option>
            <option value="EXISTS">있어요</option>
            <option value="UNKNOWN">모름</option>
          </select>
        </label>
        <label class="select-field">
          전세보증금 반환보증(HUG) 가입
          <select v-model="depositInsurance" :disabled="starting">
            <option value="">나중에 답할게요</option>
            <option value="JOINED">가입했어요</option>
            <option value="NOT_JOINED">가입하지 않았어요</option>
            <option value="UNKNOWN">모름</option>
          </select>
        </label>
      </div>
      <p v-if="startError && !startError.fields?.length" class="status-error" role="alert">
        {{ startError.message }}
      </p>
      <button class="button button-primary" type="submit" :disabled="starting">
        {{ starting ? '상담을 만드는 중…' : '상담 시작' }}
      </button>
    </form>
  </section>
</template>
