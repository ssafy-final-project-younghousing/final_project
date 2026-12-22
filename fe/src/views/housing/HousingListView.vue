<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { useResource } from '../../composables/useResource.js'
import { listHomes } from '../../api/housing.js'
import { useAuthStore } from '../../stores/auth.js'
import ResourceState from '../../components/common/ResourceState.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import HomeCard from '../../components/housing/HomeCard.vue'
const auth = useAuthStore()
const resource = useResource(
  (_, signal) => (auth.user ? listHomes(signal) : Promise.resolve({ items: [] })),
  () => auth.user?.userId,
)
</script>
<template>
  <section class="page page-wide housing-page">
    <PageHeading
      title="나에게 맞는 집을 찾아요"
      description="관심 있는 집을 저장하고 거래와 월 부담을 함께 확인하세요."
    />
    <div class="section-heading">
      <h2>관심 주택</h2>
      <RouterLink class="button button-primary" :to="{ name: 'home-new' }">집 카드 추가</RouterLink>
    </div>
    <ResourceState :has-content="Boolean(resource.data.value?.items.length)" skeleton="homes"
      :loading="resource.loading.value"
      :error="resource.error.value"
      @retry="resource.reload"
    />
    <div v-skeleton="resource.loading.value" v-if="resource.data.value?.items.length" class="housing-card-grid">
      <HomeCard v-for="card in resource.data.value.items" :key="card.homeCardId" :card="card" />
    </div>
    <div v-else-if="!resource.loading.value && !resource.error.value" class="housing-empty">
      <div>
        <p class="eyebrow">첫 집을 위한 준비</p>
        <h2>어떤 집에서 살고 싶으세요?</h2>
        <p class="muted">주소와 조건을 저장하면 집마다 비교할 기준이 생겨요.</p>
        <RouterLink class="button button-primary" :to="{ name: 'home-new' }"
          >첫 집 카드 추가</RouterLink
        >
      </div>
      <div class="housing-empty-benefits">
        <h3>집을 저장하면 함께 볼 수 있어요</h3>
        <dl class="detail-rows">
          <div>
            <dt>거래 비교</dt>
            <dd>같은 지역·유형·면적의 거래</dd>
          </div>
          <div>
            <dt>월 부담</dt>
            <dd>월세·관리비·대출 납입액</dd>
          </div>
          <div>
            <dt>주거 지원</dt>
            <dd>내 조건에 맞는 정책과 공고</dd>
          </div>
        </dl>
        <RouterLink :to="{ name: 'policies' }">지원 정책 먼저 보기 →</RouterLink>
      </div>
    </div>
    <p v-if="!auth.user" class="muted">
      집 카드 저장은 로그인 후 이용할 수 있어요. 월 부담 계산과 지원 탐색은 로그인 없이 가능해요.
    </p>
  </section>
</template>
