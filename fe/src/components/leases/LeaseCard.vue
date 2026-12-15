<script setup>
import { RouterLink } from 'vue-router'
import { displayDate, homeName, won } from '../../utils/lease.js'

defineProps({ lease: { type: Object, required: true } })
</script>

<template>
  <RouterLink
    class="panel lease-card"
    :to="{ name: 'lease-detail', params: { leaseId: lease.leaseId } }"
  >
    <div class="section-heading">
      <h2>{{ homeName(lease.homeCard) }}</h2>
      <span v-if="lease.homeCard?.deleted" class="muted">삭제된 집 카드</span>
    </div>
    <p class="muted">
      {{ displayDate(lease.currentTerms.startDate) }} –
      {{ displayDate(lease.currentTerms.endDate) }}
    </p>
    <dl>
      <div>
        <dt>보증금</dt>
        <dd>{{ won(lease.currentTerms.deposit) }}</dd>
      </div>
      <div>
        <dt>미반환액</dt>
        <dd>{{ won(lease.remaining) }}</dd>
      </div>
      <span aria-hidden="true">→</span>
    </dl>
  </RouterLink>
</template>

<style scoped>
.lease-card {
  display: block;
  color: var(--text);
  text-decoration: none;
}
.lease-card:hover {
  border-color: var(--primary);
}
.lease-card p,
.lease-card .section-heading span {
  font-size: 14px;
}
.lease-card dl {
  display: grid;
  grid-template-columns: 1fr 1fr auto;
  gap: 12px;
  align-items: center;
  border-top: 1px solid var(--border);
  margin-top: 20px;
  padding-top: 16px;
}
.lease-card dt {
  font-size: 14px;
  color: var(--muted);
}
.lease-card dd {
  font-weight: 700;
  overflow-wrap: anywhere;
}
</style>
