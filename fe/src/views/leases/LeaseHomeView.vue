<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { RouterLink, useRoute } from 'vue-router'
import { getHome } from '../../api/housing.js'
import { listLeases } from '../../api/leases.js'
import { useResource } from '../../composables/useResource.js'
import LeaseCard from '../../components/leases/LeaseCard.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { won } from '../../utils/lease.js'
const route = useRoute()
const { data, loading, error, reload } = useResource(
  async (id, signal) => ({
    home: (await getHome(id, signal)).card,
    leases: await listLeases(signal, id),
  }),
  () => route.params.homeCardId,
)
</script>
<template>
  <section class="page page-form">
    <p class="breadcrumb"><RouterLink :to="{ name: 'saved-homes' }">이전</RouterLink></p>
    <h1>내 집 카드</h1>
    <p class="muted page-intro">저장한 집과 연결된 계약을 확인하세요.</p>
    <ResourceState :has-content="Boolean(data)" skeleton="detail"

      :loading="loading"
      :error="error"
      back="/profile/homes"
      @retry="reload"
    />
    <div v-skeleton="loading" v-if="(data) && !(error)" class="stack">
      <section class="stack">
        <h2>{{ data.home.cardLabel || data.home.addressText }}</h2>
        <p class="muted">{{ data.home.addressText }}</p>
        <dl class="detail-rows">
          <div>
            <dt>계약 형태</dt>
            <dd>
              {{
                data.home.leaseType === 'JEONSE'
                  ? '전세'
                  : data.home.leaseType === 'MONTHLY_RENT'
                    ? '월세'
                    : '미입력'
              }}
            </dd>
          </div>
          <div>
            <dt>보증금</dt>
            <dd>{{ won(data.home.depositManwon * 10000) }}</dd>
          </div>
          <div>
            <dt>월세</dt>
            <dd>{{ won(data.home.monthlyRentManwon * 10000) }}</dd>
          </div>
        </dl>
      </section>
      <LeaseCard v-for="lease in data.leases" :key="lease.leaseId" :lease="lease" />
      <div class="flow-actions">
        <RouterLink
          class="button button-primary"
          :to="{ name: 'lease-new', query: { homeCardId: data.home.homeCardId } }"
          >{{ data.leases.length ? '새 계약 등록' : '계약 등록하기' }}</RouterLink
        >
      </div>
      <RouterLink
        class="text-action"
        :to="{ name: 'home-detail', params: { homeCardId: data.home.homeCardId } }"
        >이 집의 거래 비교 →</RouterLink
      >
      <RouterLink class="text-action" :to="{ name: 'saved-homes' }"
        >다른 관심 주택 선택 →</RouterLink
      >
    </div>
  </section>
</template>
