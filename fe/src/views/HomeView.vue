<script setup>
import { vSkeleton } from '../directives/skeleton.js'
import { RouterLink } from 'vue-router'
import { useAuthStore } from '../stores/auth.js'
import { useResource } from '../composables/useResource.js'
import { listHomes } from '../api/housing.js'
import HomeCard from '../components/housing/HomeCard.vue'
import InteractiveMascot from '../components/housing/InteractiveMascot.vue'
import ResourceState from '../components/common/ResourceState.vue'
const auth = useAuthStore()
const homes = useResource(
  (id, signal) => (id ? listHomes(signal) : Promise.resolve({ items: [] })),
  () => auth.user?.userId,
)
</script>
<template>
  <section class="page page-wide housing-page">
    <header class="housing-home-hero">
      <div>
        <p class="eyebrow">집을 찾는 순간부터, 안심하는 날까지</p>
        <h1>내 집을 고르는 기준,<br /><span class="title-highlight">주거안심 AI 비서</span></h1>
        <p class="muted">
          집 찾기부터 월 부담, 주거 지원과 계약까지.<br />막막했던 주거 여정을 하나씩 함께 살펴봐요.
        </p>
        <div class="housing-inline-actions">
          <RouterLink class="button button-primary" :to="{ name: 'home-new' }"
            >첫 집 찾아보기</RouterLink
          ><RouterLink class="button button-secondary" :to="{ name: 'expense-calculator' }"
            >월 부담 계산</RouterLink
          >
        </div>
      </div>
      <InteractiveMascot />
    </header>
    <section class="housing-section stack">
      <div class="section-heading">
        <h2>내가 살펴본 집</h2>
        <RouterLink :to="{ name: 'homes' }">모두 보기 →</RouterLink>
      </div>
      <ResourceState :has-content="Boolean(homes.data.value?.items.length)" skeleton="homes"
        :loading="auth.status === 'unknown' || homes.loading.value"
        :error="homes.error.value"
        @retry="homes.reload"
      />
      <div v-skeleton="homes.loading.value" v-if="homes.data.value?.items.length" class="housing-card-grid">
        <HomeCard
          v-for="card in homes.data.value.items.slice(0, 3)"
          :key="card.homeCardId"
          :card="card"
        />
      </div>
      <div v-else-if="auth.status !== 'unknown' && !homes.loading.value && !homes.error.value" class="housing-empty">
        <div>
          <h3>아직 저장한 집이 없어요</h3>
          <p class="muted">관심 있는 집을 저장하고 나만의 기준으로 비교해 보세요.</p>
          <RouterLink class="button button-outline" :to="{ name: 'home-new' }"
            >집 카드 추가</RouterLink
          >
        </div>
        <div>
          <h3>집이 없어도 시작할 수 있어요</h3>
          <p class="muted">조건에 맞는 주거 지원부터 살펴보세요.</p>
          <RouterLink class="button button-secondary" :to="{ name: 'support-profile' }"
            >맞춤 지원 찾기</RouterLink
          >
        </div>
      </div>
    </section>
    <div class="housing-card-grid housing-section">
      <RouterLink class="panel home-destination" :to="{ name: 'leases' }"
        ><span class="eyebrow">내 계약</span>
        <h2>계약과 입주를 놓치지 않게</h2>
        <p class="muted">계약 기간·입주 체크·만료 일정 확인</p></RouterLink
      ><RouterLink class="panel home-destination" :to="{ name: 'refunds' }"
        ><span class="eyebrow">반환 상담</span>
        <h2>내 보증금, 차근차근 확인해요</h2>
        <p class="muted">반환 기록과 상담에 필요한 사실 정리</p></RouterLink
      >
    </div>
  </section>
</template>
