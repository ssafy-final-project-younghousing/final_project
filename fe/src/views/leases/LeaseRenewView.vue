<script setup>
import { reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave, RouterLink, useRoute, useRouter } from 'vue-router'
import { fieldError } from '../../api/http.js'
import { getLease, renewLease } from '../../api/leases.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDate, homeName } from '../../utils/lease.js'

const route = useRoute()
const router = useRouter()
const {
  data: lease,
  loading,
  error: loadError,
  reload,
} = useResource(getLease, () => route.params.leaseId)
const terms = reactive({ startDate: '', endDate: '', deposit: '', monthlyRent: '' })
const error = ref(null)
const busy = ref(false)
const dirty = ref(false)

function nextDay(date) {
  const next = new Date(date + 'T00:00:00Z')
  next.setUTCDate(next.getUTCDate() + 1)
  return next.toISOString().slice(0, 10)
}

// 새 계약은 지금 계약이 끝난 다음 날 시작하고, 금액은 지금 조건을 기본값으로 둔다
watch(lease, (record) => {
  if (!record) return
  const { endDate, deposit, monthlyRent } = record.currentTerms
  Object.assign(terms, { startDate: nextDay(endDate), endDate: '', deposit, monthlyRent })
  dirty.value = false
})

onBeforeRouteLeave((to) => {
  if (dirty.value && to.name !== 'login') return window.confirm('입력한 내용을 저장하지 않을까요?')
})

async function save() {
  if (busy.value) return
  error.value = null
  if (terms.endDate <= terms.startDate) {
    error.value = {
      message: '종료일은 시작일보다 늦어야 해요.',
      fields: [{ field: 'endDate', reason: '종료일을 확인해 주세요.' }],
    }
    return
  }
  busy.value = true
  try {
    await renewLease(lease.value.leaseId, {
      revision: lease.value.revision,
      startDate: terms.startDate,
      endDate: terms.endDate,
      deposit: Number(terms.deposit),
      monthlyRent: Number(terms.monthlyRent),
    })
    dirty.value = false
    await router.replace({ name: 'lease-detail', params: { leaseId: lease.value.leaseId } })
  } catch (failure) {
    error.value = failure
  } finally {
    busy.value = false
  }
}

async function reloadLatest() {
  error.value = null
  await reload()
}
</script>

<template>
  <section class="page page-form" aria-labelledby="renew-title">
    <p class="breadcrumb">
      <RouterLink :to="{ name: 'lease-detail', params: { leaseId: route.params.leaseId } }"
        >내 계약 상세</RouterLink
      >
    </p>
    <h1 id="renew-title">계약 갱신</h1>
    <ResourceState
      v-if="loading || loadError"
      :loading="loading"
      :error="loadError"
      back="/leases"
      @retry="reload"
    />
    <template v-else>
      <p class="muted page-intro">
        {{ homeName(lease.homeCard) }} · 지금 계약 {{ displayDate(lease.currentTerms.startDate) }} –
        {{ displayDate(lease.currentTerms.endDate) }}
      </p>
      <p class="notice">
        갱신하면 새 계약 조건이 {{ lease.currentTerms.versionNo + 1 }}차 계약으로 저장되고, 만료
        알림은 새 종료일 기준으로 다시 잡혀요. 오타만 고치려면 '수정'을 써 주세요.
      </p>
      <form class="stack form-body" @submit.prevent="save" @input="dirty = true">
        <div class="form-columns">
          <FormField
            v-model="terms.startDate"
            label="새 계약 시작일"
            type="date"
            :min="nextDay(lease.currentTerms.endDate)"
            required
            :error="fieldError(error, 'startDate')"
          />
          <FormField
            v-model="terms.endDate"
            label="새 계약 종료일"
            type="date"
            required
            :error="fieldError(error, 'endDate')"
          />
          <FormField
            v-model="terms.deposit"
            label="보증금 (원)"
            type="number"
            min="0"
            :max="Number.MAX_SAFE_INTEGER"
            required
            :error="fieldError(error, 'deposit')"
          />
          <FormField
            v-model="terms.monthlyRent"
            label="월세 (원)"
            type="number"
            min="0"
            :max="Number.MAX_SAFE_INTEGER"
            required
            :error="fieldError(error, 'monthlyRent')"
          />
        </div>
        <div v-if="error?.code === 'LEASE_REVISION_CONFLICT'" class="panel stack">
          <h2>계약 정보가 먼저 변경됐어요</h2>
          <p class="status-error" role="alert">{{ error.message }}</p>
          <button class="button button-secondary" type="button" @click="reloadLatest">
            최신 내용 불러오기
          </button>
        </div>
        <p v-else-if="error && !error.fields?.length" class="status-error" role="alert">
          {{ error.message }}
        </p>
        <div class="button-row">
          <RouterLink
            class="button button-secondary"
            :to="{ name: 'lease-detail', params: { leaseId: lease.leaseId } }"
            >취소</RouterLink
          >
          <button
            class="button button-primary"
            type="submit"
            :disabled="busy || error?.code === 'LEASE_REVISION_CONFLICT'"
          >
            갱신 저장
          </button>
        </div>
      </form>
    </template>
  </section>
</template>

<style scoped>
.form-body {
  margin-top: 24px;
}
</style>
