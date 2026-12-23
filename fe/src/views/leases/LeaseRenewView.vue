<script setup>
import QuestionFlow from '../../components/common/QuestionFlow.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { nextTick, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import UnsavedChangesDialog from '../../components/common/UnsavedChangesDialog.vue'
import { getLease, renewLease } from '../../api/leases.js'
import LeaseTermsFields from '../../components/leases/LeaseTermsFields.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDate, homeName, won } from '../../utils/lease.js'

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
const baseline = ref({})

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
  baseline.value = { ...terms }
  dirty.value = false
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
  const changed = Object.fromEntries(
    Object.entries(terms).filter(([key, value]) => value !== baseline.value[key]),
  )
  error.value = null
  await reload()
  await nextTick()
  if (lease.value) {
    Object.assign(terms, changed)
    dirty.value = Object.keys(changed).length > 0
  }
}
</script>

<template>
  <section class="page page-form" aria-labelledby="renew-title">
    <p class="breadcrumb">
      <RouterLink :to="{ name: 'lease-detail', params: { leaseId: route.params.leaseId } }"
        >내 계약 상세</RouterLink
      >
    </p>
    <h1 id="renew-title">새 계약 조건을 등록해요</h1>
    <ResourceState
      :has-content="Boolean(lease)"
      skeleton="lease-form"
      :loading="loading"
      :error="loadError"
      back="/leases"
      @retry="reload"
    />
    <div class="skeleton-inline" v-skeleton="loading" v-if="lease && !loadError">
      <p class="muted page-intro">
        {{ homeName(lease.homeCard) }} · 지금 계약 {{ displayDate(lease.currentTerms.startDate) }} –
        {{ displayDate(lease.currentTerms.endDate) }}
      </p>
      <p class="notice">
        갱신하면 {{ lease.currentTerms.versionNo + 1 }}차 계약으로 저장돼요. 기존 조건은 이력으로
        남고 새 조건이 현재 계약에 반영돼요.
      </p>
      <QuestionFlow
        :key="route.fullPath"
        :busy="busy"
        :questions="[
          '보증금은 얼마인가요?',
          '월세는 얼마인가요?',
          '계약은 언제 시작하나요?',
          '계약은 언제 끝나나요?',
        ]"
        class="stack form-body"
        @finish="save"
        @input="dirty = true"
      >
        <template #context
          ><RouterLink
            class="text-action"
            :to="{ name: 'lease-detail', params: { leaseId: route.params.leaseId } }"
            >취소</RouterLink
          ></template
        ><template #default="{ index }"
          ><LeaseTermsFields
            :index="index"
            :model-value="terms"
            money-first
            renew
            :disabled="busy"
            :error="error"
            :min-start-date="nextDay(lease.currentTerms.endDate)"
            @update:model-value="Object.assign(terms, $event)"
          />
          <p class="muted">
            보증금 {{ won(lease.currentTerms.deposit) }} → {{ won(Number(terms.deposit) || 0) }} ·
            계약 이력 v{{ lease.currentTerms.versionNo }} → v{{ lease.currentTerms.versionNo + 1 }}
          </p>
          <div v-if="error?.code === 'LEASE_REVISION_CONFLICT'" class="panel stack">
            <h2>계약 정보가 먼저 변경됐어요</h2>
            <p class="status-error" role="alert">{{ error.message }}</p>
            <button class="button button-secondary" type="button" @click="reloadLatest">
              최신 내용 불러오기
            </button>
          </div>
          <p v-else-if="error" class="status-error" role="alert">
            {{ error.message }}
          </p> </template
        ><template #finish>
          <button
            class="button button-primary"
            type="submit"
            :disabled="busy || error?.code === 'LEASE_REVISION_CONFLICT'"
          >
            갱신 저장
          </button>
        </template></QuestionFlow
      >
    </div>
    <UnsavedChangesDialog :dirty="dirty" :pending="busy" />
  </section>
</template>

<style scoped>
.form-body {
  margin-top: 24px;
}
</style>
