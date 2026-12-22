<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, ref } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fieldError } from '../../api/http.js'
import { getLease } from '../../api/leases.js'
import { createRefund } from '../../api/refunds.js'
import { createRequestKeys } from '../../api/requestKeys.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { todayInKorea, won } from '../../utils/lease.js'

const route = useRoute()
const {
  data: lease,
  loading,
  error: loadError,
  reload,
} = useResource(getLease, () => route.params.leaseId)
const paidOn = ref('')
const amount = ref('')
const pending = ref(false)
const error = ref(null)
const result = ref(null)
const keyFor = createRequestKeys()
const today = todayInKorea()
const preview = computed(() => Math.max(0, (lease.value?.remaining ?? 0) - Number(amount.value)))
const detail = computed(() => ({ name: 'lease-detail', params: { leaseId: route.params.leaseId } }))

async function save() {
  if (pending.value) return
  pending.value = true
  error.value = null
  try {
    const payload = { paidOn: paidOn.value, amount: Number(amount.value) }
    result.value = await createRefund(lease.value.leaseId, payload, keyFor(payload))
  } catch (failure) {
    error.value = failure
  } finally {
    pending.value = false
  }
}
</script>

<template>
  <section class="page page-detail" aria-labelledby="refund-title">
    <p class="breadcrumb"><RouterLink :to="detail">내 계약 상세</RouterLink></p>
    <h1 id="refund-title">
      {{ result ? '반환 기록을 저장했어요' : '돌려받은 보증금을 기록해요' }}
    </h1>
    <p class="muted page-intro">
      {{
        result
          ? '계약 상세에서 반환 기록을 확인할 수 있어요.'
          : '입금일과 실제 받은 금액을 입력하세요.'
      }}
    </p>
    <ResourceState :has-content="Boolean(lease)" skeleton="refund-form"

      :loading="loading"
      :error="loadError"
      back="/leases"
      @retry="reload"
    />
    <div v-skeleton="loading" v-if="(lease) && !(loadError) && (result)" class="panel stack">
      <dl class="detail-rows">
        <div>
          <dt>현재 보증금</dt>
          <dd>{{ won(lease.currentTerms.deposit) }}</dd>
        </div>
        <div>
          <dt>돌려받은 금액</dt>
          <dd>{{ won(result.totalRefunded) }}</dd>
        </div>
        <div>
          <dt>미반환액</dt>
          <dd>{{ won(result.remaining) }}</dd>
        </div>
      </dl>
      <div class="button-row">
        <RouterLink class="button button-secondary" :to="detail">계약 상세</RouterLink>
        <RouterLink
          class="button button-primary"
          :to="{ name: 'consultation-new', params: { leaseId: lease.leaseId } }"
          >반환 상담 시작</RouterLink
        >
      </div>
    </div>
    <div v-skeleton="loading" v-if="(lease) && !(loadError) && !(result) && (lease.remaining <= 0)" class="panel stack">
      <h2>남은 보증금이 없어요</h2>
      <RouterLink class="button button-secondary" :to="detail">계약 상세</RouterLink>
    </div>
    <form v-skeleton="loading" v-if="(lease) && !(loadError) && !(result) && !(lease.remaining <= 0)" class="stack" @submit.prevent="save">
      <FormField
        v-model="paidOn"
        label="입금일"
        type="date"
        :max="today"
        required
        :disabled="pending"
        :error="fieldError(error, 'paidOn')"
      />
      <FormField
        v-model="amount"
        label="반환 금액 (원)"
        type="number"
        min="1"
        :max="lease.remaining"
        required
        :disabled="pending"
        :error="fieldError(error, 'amount')"
      />
      <p class="muted">
        보증금 {{ won(lease.currentTerms.deposit) }} · 반환 누계 {{ won(lease.totalRefunded) }} ·
        저장 후 미반환액 {{ won(preview) }}
      </p>
      <p v-if="error" class="status-error" role="alert">{{ error.message }}</p>
      <div class="button-row">
        <RouterLink class="button button-secondary" :to="detail">취소</RouterLink>
        <button class="button button-primary" type="submit" :disabled="pending">
          반환 기록 저장
        </button>
      </div>
    </form>
  </section>
</template>
