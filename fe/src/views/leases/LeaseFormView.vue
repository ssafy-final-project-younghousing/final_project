<script setup>
import QuestionFlow from '../../components/common/QuestionFlow.vue'
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { getHome } from '../../api/housing.js'
import UnsavedChangesDialog from '../../components/common/UnsavedChangesDialog.vue'
import { createLease, getLease, updateLease } from '../../api/leases.js'
import { createRequestKeys } from '../../api/requestKeys.js'
import LeaseTermsFields from '../../components/leases/LeaseTermsFields.vue'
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
const home = useResource(
  (id, signal) => (id ? getHome(id, signal) : Promise.resolve(null)),
  () => (editing.value ? null : sourceHome.value),
)
watch(
  () => home.data.value,
  (value) => {
    if (!value) return
    terms.deposit = Number(value.card.depositManwon) * 10000
    terms.monthlyRent = Number(value.card.monthlyRentManwon) * 10000
    dirty.value = false
  },
)
const error = ref(null)
const busy = ref(false)
const dirty = ref(false)
const baseline = ref({})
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
  baseline.value = { ...terms }
  dirty.value = false
})
watch(sourceHome, (id) => {
  homeCardId.value = id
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
  <section class="page page-form" aria-labelledby="lease-form-title">
    <p class="breadcrumb"><RouterLink :to="{ name: 'leases' }">내 계약</RouterLink></p>
    <h1 id="lease-form-title">
      {{ editing ? '계약 조건을 수정해요' : '계약 내용을 확인해 주세요' }}
    </h1>
    <p v-if="lease" class="muted page-intro">{{ homeName(lease.homeCard) }}</p>
    <p v-else class="muted page-intro">
      {{
        home.data.value?.card?.cardLabel ||
        home.data.value?.card?.addressText ||
        '계약을 연결할 집을 먼저 선택해 주세요.'
      }}
    </p>

    <ResourceState
      skeleton="lease-form"
      v-if="editing && (loading || loadError)"
      :loading="loading"
      :error="loadError"
      back="/leases"
      @retry="reload"
    />
    <template v-else-if="!editing && !sourceHome"
      ><RouterLink
        class="button button-primary"
        :to="{ name: 'saved-homes', query: { for: 'lease' } }"
        >저장한 집 선택하기</RouterLink
      ></template
    >
    <ResourceState
      skeleton="lease-form"
      v-else-if="!editing && (home.loading.value || home.error.value)"
      :loading="home.loading.value"
      :error="home.error.value"
      back="/profile/homes?for=lease"
      @retry="home.reload"
    />
    <QuestionFlow
      :key="route.fullPath"
      :busy="busy"
      :questions="
        editing
          ? [
              '보증금은 얼마인가요?',
              '월세는 얼마인가요?',
              '계약은 언제 시작하나요?',
              '계약은 언제 끝나나요?',
            ]
          : [
              '계약은 언제 시작하나요?',
              '계약은 언제 끝나나요?',
              '보증금은 얼마인가요?',
              '월세는 얼마인가요?',
            ]
      "
      v-else
      class="stack"
      @finish="save"
      @input="dirty = true"
    >
      <template #context><RouterLink class="text-action" :to="cancelTo">취소</RouterLink></template
      ><template #default="{ index }"
        ><LeaseTermsFields
          :index="index"
          :model-value="terms"
          :money-first="editing"
          :disabled="busy"
          :error="error"
          @update:model-value="Object.assign(terms, $event)"
        />
        <div v-if="error?.code === 'LEASE_REVISION_CONFLICT'" class="panel stack">
          <h2>계약 정보가 먼저 변경됐어요</h2>
          <p class="status-error" role="alert">{{ error.message }}</p>
          <button class="button button-secondary" type="button" @click="reloadLatest">
            최신 내용 불러오기
          </button>
        </div>
        <p v-else-if="error" class="status-error" role="alert">{{ error.message }}</p>
        <p class="muted">
          {{
            editing
              ? '입력 실수를 고치는 화면이에요. 재계약했다면 계약 갱신에서 새 조건을 등록하세요.'
              : '저장한 집에서 불러온 금액이 실제 계약 내용과 같은지 확인해 주세요.'
          }}
        </p> </template
      ><template #finish>
        <button
          class="button button-primary"
          type="submit"
          :disabled="busy || error?.code === 'LEASE_REVISION_CONFLICT'"
        >
          {{ editing ? '변경 저장' : '계약 저장' }}
        </button>
      </template></QuestionFlow
    >
    <UnsavedChangesDialog :dirty="dirty" :pending="busy" />
  </section>
</template>
