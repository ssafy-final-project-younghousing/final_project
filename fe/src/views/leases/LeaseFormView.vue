<script setup>
import { computed, reactive, ref, watch } from 'vue'
import { onBeforeRouteLeave, RouterLink, useRoute, useRouter } from 'vue-router'
import { fieldError } from '../../api/http.js'
import { createLease, getLease, updateLease } from '../../api/leases.js'
import { createRequestKeys } from '../../api/requestKeys.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { homeName } from '../../utils/lease.js'

const route = useRoute()
const router = useRouter()
const leaseId = computed(() => route.params.leaseId)
const editing = computed(() => Boolean(leaseId.value))
const {
  data: lease,
  loading,
  error: loadError,
  reload,
} = useResource(
  (id, signal) => (id ? getLease(id, signal) : null),
  () => leaseId.value,
)
const sourceHome = computed(() => {
  const id = route.query.homeCardId
  return typeof id === 'string' && /^[1-9]\d*$/.test(id) && Number.isSafeInteger(Number(id))
    ? id
    : ''
})
const terms = reactive({ startDate: '', endDate: '', deposit: '', monthlyRent: '' })
const homeCardId = ref(sourceHome.value)
const error = ref(null)
const busy = ref(false)
const dirty = ref(false)
const keyFor = createRequestKeys()

const cancelTo = computed(() => {
  if (editing.value) return { name: 'lease-detail', params: { leaseId: leaseId.value } }
  if (sourceHome.value) return { name: 'home-leases', params: { homeCardId: sourceHome.value } }
  return { name: 'leases' }
})

watch(lease, (record) => {
  if (!record) return
  const { startDate, endDate, deposit, monthlyRent } = record.currentTerms
  Object.assign(terms, { startDate, endDate, deposit, monthlyRent })
  dirty.value = false
})
watch(sourceHome, (id) => {
  homeCardId.value = id
})

onBeforeRouteLeave((to) => {
  if (dirty.value && to.name !== 'login') return window.confirm('수정한 내용을 저장하지 않을까요?')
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
  const payload = {
    ...terms,
    deposit: Number(terms.deposit),
    monthlyRent: Number(terms.monthlyRent),
  }
  busy.value = true
  try {
    let result
    if (editing.value) {
      const changes = Object.fromEntries(
        Object.entries(payload).filter(
          ([field, value]) => lease.value.currentTerms[field] !== value,
        ),
      )
      if (Object.keys(changes).length) {
        result = await updateLease(leaseId.value, { revision: lease.value.revision, ...changes })
      } else {
        result = lease.value
      }
    } else {
      const registration = { homeCardId: Number(homeCardId.value), ...payload }
      result = await createLease(registration, keyFor(registration))
    }
    dirty.value = false
    await router.replace({ name: 'lease-detail', params: { leaseId: result.leaseId } })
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
  <section class="page page-form" aria-labelledby="lease-form-title">
    <p class="breadcrumb"><RouterLink :to="{ name: 'leases' }">내 계약</RouterLink></p>
    <h1 id="lease-form-title">{{ editing ? '계약 조건 수정' : '계약 내용을 확인해 주세요' }}</h1>
    <p v-if="lease" class="muted page-intro">{{ homeName(lease.homeCard) }}</p>
    <p v-else class="muted page-intro">실제 계약서의 기간과 금액을 입력해 주세요.</p>

    <ResourceState
      v-if="editing && (loading || loadError)"
      :loading="loading"
      :error="loadError"
      back="/leases"
      @retry="reload"
    />
    <form v-else class="stack" @submit.prevent="save" @input="dirty = true">
      <FormField
        v-if="!editing && !sourceHome"
        v-model="homeCardId"
        label="집 카드 번호"
        type="number"
        min="1"
        :max="Number.MAX_SAFE_INTEGER"
        required
        help="등록할 집 카드의 번호를 입력해 주세요."
        :error="fieldError(error, 'homeCardId')"
      />
      <div class="form-columns">
        <FormField
          v-model="terms.startDate"
          label="계약 시작일"
          type="date"
          required
          :error="fieldError(error, 'startDate')"
        />
        <FormField
          v-model="terms.endDate"
          label="계약 종료일"
          type="date"
          required
          :error="fieldError(error, 'endDate')"
        />
        <FormField
          v-model="terms.deposit"
          label="실제 보증금 (원)"
          type="number"
          min="0"
          :max="Number.MAX_SAFE_INTEGER"
          required
          :error="fieldError(error, 'deposit')"
        />
        <FormField
          v-model="terms.monthlyRent"
          label="실제 월세 (원)"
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
      <p v-else-if="error" class="status-error" role="alert">{{ error.message }}</p>
      <div class="button-row">
        <RouterLink class="button button-secondary" :to="cancelTo">취소</RouterLink>
        <button
          class="button button-primary"
          type="submit"
          :disabled="busy || error?.code === 'LEASE_REVISION_CONFLICT'"
        >
          계약 저장
        </button>
      </div>
    </form>
  </section>
</template>
