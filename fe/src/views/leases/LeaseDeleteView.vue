<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { deleteLease, getLease } from '../../api/leases.js'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDate, homeName, won } from '../../utils/lease.js'
const route = useRoute(),
  router = useRouter()
const { data: lease, loading, error, reload } = useResource(getLease, () => route.params.leaseId)
const agreed = ref(false),
  pending = ref(false),
  failure = ref(null)
async function remove() {
  if (!agreed.value || pending.value) return
  pending.value = true
  try {
    await deleteLease(lease.value.leaseId)
    await router.replace({ name: 'leases' })
  } catch (error) {
    failure.value = error
  } finally {
    pending.value = false
  }
}
</script>
<template>
  <section class="page page-detail">
    <p class="breadcrumb">
      <RouterLink :to="{ name: 'lease-detail', params: { leaseId: route.params.leaseId } }"
        >이전</RouterLink
      >
    </p>
    <h1>계약을 삭제할까요?</h1>
    <p class="page-intro muted">삭제할 계약과 연결된 기록을 확인하세요.</p>
    <ResourceState :has-content="Boolean(lease)" skeleton="detail"

      :loading="loading"
      :error="error"
      back="/leases"
      @retry="reload"
    />
    <form v-skeleton="loading" v-if="(lease) && !(error)" class="stack" @submit.prevent="remove">
      <section>
        <h2>{{ homeName(lease.homeCard) }}</h2>
        <dl class="detail-rows">
          <div>
            <dt>계약 기간</dt>
            <dd>
              {{ displayDate(lease.currentTerms.startDate) }} –
              {{ displayDate(lease.currentTerms.endDate) }}
            </dd>
          </div>
          <div>
            <dt>보증금</dt>
            <dd>{{ won(lease.currentTerms.deposit) }}</dd>
          </div>
        </dl>
      </section>
      <p class="notice">
        삭제하면 계약과 연결된 반환·상담 기록을 화면에서 조회할 수 없어요. 저장한 집 카드는
        유지돼요.
      </p>
      <label class="agreement"
        ><input v-model="agreed" type="checkbox" :disabled="pending" required />삭제할 계약과 기록을
        확인했어요.</label
      >
      <p v-if="failure" role="alert" class="status-error">{{ failure.message }}</p>
      <div class="button-row">
        <RouterLink
          class="button button-secondary"
          :to="{ name: 'lease-detail', params: { leaseId: route.params.leaseId } }"
          >취소</RouterLink
        >
        <button class="button button-danger" type="submit" :disabled="!agreed || pending">
          {{ pending ? '삭제 중…' : '계약 삭제' }}
        </button>
      </div>
    </form>
  </section>
</template>
