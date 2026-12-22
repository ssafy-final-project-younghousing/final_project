<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { listLeases } from '../../api/leases.js'
import { useAuthStore } from '../../stores/auth.js'
import LeaseCard from '../../components/leases/LeaseCard.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { homeName } from '../../utils/lease.js'

const route = useRoute()
const auth = useAuthStore()
const homeCardId = computed(() => route.params.homeCardId)
const { data, loading, error, reload } = useResource(
  (_, signal) => (auth.user ? listLeases(signal, homeCardId.value) : Promise.resolve([])),
  () => [homeCardId.value, auth.user?.userId],
)
const leases = computed(() =>
  (data.value || []).toSorted((a, b) =>
    a.currentTerms.endDate.localeCompare(b.currentTerms.endDate),
  ),
)
const registerRoute = computed(() => ({
  name: homeCardId.value ? 'lease-new' : 'saved-homes',
  query: homeCardId.value ? { homeCardId: homeCardId.value } : { for: 'lease' },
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
    <ResourceState :has-content="Boolean(data)" skeleton="leases"

      :loading="loading"
      :error="error"
      :back="homeCardId ? { name: 'leases' } : undefined"
      @retry="reload"
    />
    <div v-skeleton="loading" v-if="(data) && !(error)" class="lease-list-layout">
      <div v-if="leases.length" class="stack">
        <LeaseCard v-for="lease in leases" :key="lease.leaseId" :lease="lease" />
      </div>
      <section v-else class="stack">
        <div class="panel stack">
          <span class="eyebrow">{{ auth.user ? '첫 계약 시작하기' : '비로그인 둘러보기' }}</span>
          <h2>{{ auth.user ? '등록된 계약이 없어요' : '계약과 입주 일정을 한눈에 관리해요' }}</h2>
          <p class="muted">
            집 카드에 계약을 등록하면 입주 체크리스트, 계약 조건, 보증금 반환 기록까지 한곳에서
            이어서 관리할 수 있어요.
          </p>
          <div class="housing-inline-actions">
            <RouterLink v-if="auth.user" class="button button-primary" :to="registerRoute"
              >집 선택하기</RouterLink
            >
            <RouterLink v-else class="button button-primary" :to="{ name: 'login' }"
              >로그인하고 계약 등록하기</RouterLink
            >
          </div>
        </div>
      </section>
      <aside v-if="leases.length" class="panel stack">
        <h2>집 카드와 계약</h2>
        <p class="muted">집 카드를 삭제해도 등록한 계약은 남아요.</p>
        <RouterLink
          class="button button-outline"
          :to="{ name: 'saved-homes', query: { for: 'lease' } }"
          >집 카드 목록</RouterLink
        >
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
  .lease-list-layout,
  .lease-empty-grid {
    grid-template-columns: 1fr;
  }
}
</style>
