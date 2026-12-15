<script setup>
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { listLeases } from '../../api/leases.js'
import LeaseCard from '../../components/leases/LeaseCard.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { homeName } from '../../utils/lease.js'

const route = useRoute()
const homeCardId = computed(() => route.params.homeCardId)
const { data, loading, error, reload } = useResource(
  (id, signal) => listLeases(signal, id),
  () => homeCardId.value,
)
const leases = computed(() =>
  (data.value || []).toSorted((a, b) =>
    a.currentTerms.endDate.localeCompare(b.currentTerms.endDate),
  ),
)
const registerRoute = computed(() => ({
  name: 'lease-new',
  query: { homeCardId: homeCardId.value },
}))
</script>

<template>
  <section class="page page-wide" aria-labelledby="leases-title">
    <p v-if="homeCardId" class="breadcrumb">
      <RouterLink :to="{ name: 'leases' }">내 계약</RouterLink> / 집 카드
    </p>
    <h1 id="leases-title">{{ homeCardId ? homeName(leases[0]?.homeCard) : '내 계약' }}</h1>
    <p v-if="!loading && !error" class="muted page-intro">
      전체 {{ leases.length }}건 · 만료가 가까운 순
    </p>
    <ResourceState
      v-if="loading || error"
      :loading="loading"
      :error="error"
      :back="homeCardId ? { name: 'leases' } : undefined"
      @retry="reload"
    />
    <div v-else class="lease-list-layout">
      <div v-if="leases.length" class="stack">
        <LeaseCard v-for="lease in leases" :key="lease.leaseId" :lease="lease" />
      </div>
      <section v-else class="panel stack">
        <h2>등록된 계약이 없어요</h2>
        <p class="muted">
          집 카드에 계약을 등록하면 입주 체크와 보증금 반환 내역을 확인할 수 있어요.
        </p>
        <RouterLink class="button button-primary" :to="registerRoute">계약 등록</RouterLink>
      </section>
      <aside v-if="leases.length" class="panel stack">
        <h2>집 카드와 계약</h2>
        <p class="muted">집 카드를 삭제해도 등록한 계약은 남아요.</p>
        <RouterLink class="button button-outline" :to="registerRoute">새 계약 등록</RouterLink>
      </aside>
    </div>
  </section>
</template>

<style scoped>
.lease-list-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(220px, 35%);
  gap: 24px;
  align-items: start;
}
.lease-list-layout > section:only-child {
  grid-column: 1 / -1;
}
@media (max-width: 720px) {
  .lease-list-layout {
    grid-template-columns: 1fr;
  }
}
</style>
