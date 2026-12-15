<script setup>
import { RouterLink } from 'vue-router'
import { listLeases } from '../../api/leases.js'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDate, homeName, won } from '../../utils/lease.js'

const { data: leases, loading, error, reload } = useResource((_, signal) => listLeases(signal))
</script>

<template>
  <section class="page page-form" aria-labelledby="refund-select-title">
    <h1 id="refund-select-title">보증금 반환 상담</h1>
    <p class="muted page-intro">반환 기록과 상담을 이어갈 계약을 선택해 주세요.</p>
    <ResourceState v-if="loading || error" :loading="loading" :error="error" @retry="reload" />
    <div v-else-if="!leases.length" class="panel stack">
      <h2>선택할 계약이 없어요</h2>
      <p class="muted">보증금 반환을 관리하려면 먼저 계약을 등록해 주세요.</p>
      <RouterLink class="button button-primary" :to="{ name: 'leases' }"
        >내 계약으로 이동</RouterLink
      >
    </div>
    <div v-else class="stack">
      <RouterLink
        v-for="lease in leases"
        :key="lease.leaseId"
        class="panel refund-lease"
        :to="{ name: 'lease-detail', params: { leaseId: lease.leaseId } }"
      >
        <div>
          <h2>{{ homeName(lease.homeCard) }}</h2>
          <p class="muted">
            {{ displayDate(lease.currentTerms.startDate) }} –
            {{ displayDate(lease.currentTerms.endDate) }}
          </p>
        </div>
        <strong>미반환액 {{ won(lease.remaining) }} <span aria-hidden="true">→</span></strong>
      </RouterLink>
    </div>
  </section>
</template>

<style scoped>
.refund-lease {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  color: var(--text);
  text-decoration: none;
}
.refund-lease:hover {
  border-color: var(--primary);
}
.refund-lease p {
  font-size: 14px;
}
.refund-lease strong {
  overflow-wrap: anywhere;
}
@media (max-width: 520px) {
  .refund-lease {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
