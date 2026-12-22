<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { getLease, saveLeaseCheck } from '../../api/leases.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import UnsavedChangesDialog from '../../components/common/UnsavedChangesDialog.vue'
import ContractDocuments from '../../components/leases/ContractDocuments.vue'
import { useResource } from '../../composables/useResource.js'
import { checkLabels, displayDate, homeName, todayInKorea } from '../../utils/lease.js'
const route = useRoute(),
  router = useRouter()
const editing = computed(() => route.name === 'lease-checks-edit')
const { data: lease, loading, error, reload } = useResource(getLease, () => route.params.leaseId)
const dates = reactive({ MOVE_IN_REPORT: '', FIXED_DATE: '' }),
  initial = ref({})
const busy = ref(false),
  failure = ref(null),
  fieldErrors = reactive({})
const dirty = computed(
  () => Boolean(lease.value) && Object.keys(dates).some((key) => dates[key] !== initial.value[key]),
)
const returnTo = computed(() =>
  route.query.from === 'consultation-info'
    ? {
        name: 'consultation-info',
        params: { leaseId: route.params.leaseId },
        query: { caseId: route.query.caseId },
      }
    : route.query.from === 'consultation-new'
      ? { name: 'consultation-new', params: { leaseId: route.params.leaseId } }
      : { name: 'lease-checks', params: { leaseId: route.params.leaseId } },
)
watch(lease, (value) => {
  if (!value) return
  for (const key of Object.keys(dates))
    dates[key] = value.checks.find((check) => check.checkType === key)?.confirmedDate || ''
  initial.value = { ...dates }
})
async function save() {
  if (busy.value) return
  for (const key of Object.keys(dates)) {
    fieldErrors[key] = ''
    if (initial.value[key] && !dates[key]) {
      fieldErrors[key] = '저장된 날짜는 삭제할 수 없어요. 확인한 날짜로 수정해 주세요.'
      return
    }
  }
  busy.value = true
  failure.value = null
  try {
    for (const key of Object.keys(dates)) {
      if (dates[key] && dates[key] !== initial.value[key]) {
        await saveLeaseCheck(lease.value.leaseId, key, dates[key])
        initial.value = { ...initial.value, [key]: dates[key] }
      }
    }
    await router.replace(returnTo.value)
  } catch (error) {
    failure.value = error
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <section class="page page-detail">
    <p class="breadcrumb">
      <RouterLink
        :to="
          editing ? returnTo : { name: 'lease-detail', params: { leaseId: route.params.leaseId } }
        "
        >이전</RouterLink
      >
    </p>
    <h1>{{ editing ? '입주 확인 날짜를 수정해요' : '입주 체크' }}</h1>
    <p class="page-intro muted">
      {{
        editing
          ? '기록해 둔 내용을 불러왔어요. 바꿀 날짜만 수정하세요.'
          : lease
            ? homeName(lease.homeCard) + ' · 입주일 ' + displayDate(lease.currentTerms.startDate)
            : '전입신고와 확정일자를 확인해 주세요.'
      }}
    </p>
    <ResourceState :has-content="Boolean(lease)" skeleton="checks"

      :loading="loading"
      :error="error"
      back="/leases"
      @retry="reload"
    />
    <form v-skeleton="loading" v-if="(lease) && !(error) && (editing)" class="stack" @submit.prevent="save">
      <FormField
        v-for="(label, key) in checkLabels"
        :key="key"
        v-model="dates[key]"
        :label="label + ' 확인일'"
        type="date"
        :max="todayInKorea()"
        :disabled="busy"
        :error="fieldErrors[key]"
      />
      <p class="muted">
        확인하지 않은 날짜는 비워 두세요. 이미 저장한 확인일은 여기서 삭제하지 않아요.
      </p>
      <ContractDocuments />
      <p v-if="failure" class="status-error" role="alert">
        {{ failure.message }} 이미 저장된 항목은 유지돼요.
      </p>
      <div class="button-row">
        <RouterLink :to="returnTo" class="button button-secondary">취소</RouterLink
        ><button class="button button-primary" type="submit" :disabled="busy || !dirty">
          변경 저장
        </button>
      </div>
    </form>
    <div v-skeleton="loading" v-if="(lease) && !(error) && !(editing)" class="stack">
      <dl class="detail-rows">
        <div v-for="(label, key) in checkLabels" :key="key">
          <dt>{{ label }} 확인일</dt>
          <dd>{{ displayDate(dates[key]) }}</dd>
        </div>
      </dl>
      <ContractDocuments />
      <div class="flow-actions">
        <RouterLink
          class="button button-primary"
          :to="{ name: 'lease-checks-edit', params: { leaseId: route.params.leaseId } }"
          >확인 날짜 수정</RouterLink
        >
      </div>
    </div>
    <UnsavedChangesDialog :dirty="editing && dirty" :pending="busy" />
  </section>
</template>
