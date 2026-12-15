<script setup>
import { reactive, watch } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { fieldError } from '../../api/http.js'
import { getLease, saveLeaseCheck } from '../../api/leases.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { checkLabels, homeName } from '../../utils/lease.js'

const route = useRoute()
const { data: lease, loading, error, reload } = useResource(getLease, () => route.params.leaseId)
const progress = reactive(
  Object.fromEntries(
    Object.keys(checkLabels).map((type) => [
      type,
      { date: '', pending: false, error: '', saved: false },
    ]),
  ),
)

watch(lease, (record) => {
  for (const [type, item] of Object.entries(progress)) {
    item.date = record?.checks.find((check) => check.checkType === type)?.confirmedDate || ''
    item.saved = false
    item.error = ''
  }
})

async function save(type) {
  const item = progress[type]
  if (item.pending) return
  item.pending = true
  item.error = ''
  item.saved = false

  try {
    await saveLeaseCheck(lease.value.leaseId, type, item.date)
    item.saved = true
  } catch (failure) {
    item.error = fieldError(failure, 'confirmedDate') || failure.message
  } finally {
    item.pending = false
  }
}
</script>

<template>
  <section class="page page-form" aria-labelledby="checks-title">
    <p class="breadcrumb">
      <RouterLink :to="{ name: 'lease-detail', params: { leaseId: route.params.leaseId } }"
        >내 계약 상세</RouterLink
      >
    </p>
    <h1 id="checks-title">입주 체크</h1>
    <p class="muted page-intro">
      {{ lease ? homeName(lease.homeCard) : '전입신고와 확정일자를 확인해 주세요.' }}
    </p>
    <ResourceState
      v-if="loading || error"
      :loading="loading"
      :error="error"
      back="/leases"
      @retry="reload"
    />
    <div v-else class="stack">
      <form
        v-for="(label, type) in checkLabels"
        :key="type"
        class="panel stack"
        @submit.prevent="save(type)"
      >
        <h2>{{ label }}</h2>
        <FormField
          v-model="progress[type].date"
          :label="label + ' 확인일'"
          type="date"
          required
          :disabled="progress[type].pending"
          :error="progress[type].error"
          @input="progress[type].saved = false"
        />
        <button class="button button-primary" type="submit" :disabled="progress[type].pending">
          {{ label }} 저장
        </button>
        <p v-if="progress[type].saved" class="muted" role="status">
          {{ label }} 확인일을 저장했어요.
        </p>
      </form>
    </div>
  </section>
</template>
