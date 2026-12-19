<script setup>
import { RouterLink } from 'vue-router'
import { listHomes } from '../../api/housing.js'
import HomeCard from '../../components/housing/HomeCard.vue'
import { listLeases } from '../../api/leases.js'
import ResourceState from '../../components/common/ResourceState.vue'
import UserAvatar from '../../components/common/UserAvatar.vue'
import { useResource } from '../../composables/useResource.js'
import { useAuthStore } from '../../stores/auth.js'
import { displayDate, homeName, won } from '../../utils/lease.js'

const auth = useAuthStore()
const homes = useResource((_, signal) => listHomes(signal))
const { data: leases, loading, error, reload } = useResource((_, signal) => listLeases(signal))
</script>

<template>
  <section v-if="auth.user" class="page page-wide" aria-labelledby="profile-title">
    <h1 id="profile-title">내 프로필</h1>
    <div class="profile-layout">
      <section class="panel profile-card" aria-label="계정 관리">
        <UserAvatar :name="auth.user.nickname" :src="auth.user.profileImageUrl" />
        <h2>{{ auth.user.nickname }}님</h2>
        <p class="muted">내 정보와 주거 기록을 관리해요.</p>
        <div class="profile-actions">
          <RouterLink :to="{ name: 'logout' }">로그아웃</RouterLink>
          <!-- TODO: 회원탈퇴 API가 제공되면 연결한다. -->
          <button type="button" disabled>회원탈퇴</button>
        </div>
      </section>
      <section class="stack" aria-labelledby="profile-leases">
        <section class="stack" aria-label="내가 저장한 집">
          <div class="section-heading">
            <h2>내가 저장한 집</h2>
            <RouterLink :to="{ name: 'homes' }">전체 보기</RouterLink>
          </div>
          <ResourceState
            :loading="homes.loading.value"
            :error="homes.error.value"
            @retry="homes.reload"
          />
          <HomeCard
            v-for="home in (homes.data.value?.items || []).slice(0, 2)"
            :key="home.homeCardId"
            :card="home"
          />
          <RouterLink
            v-if="!homes.loading.value && !homes.error.value && !homes.data.value?.items?.length"
            class="button button-outline"
            :to="{ name: 'home-new' }"
            >첫 집 카드 추가</RouterLink
          >
          <RouterLink class="housing-text-action" :to="{ name: 'support-profile' }"
            >내 지원 조건 확인·수정 →</RouterLink
          >
        </section>
        <div class="section-heading">
          <h2 id="profile-leases">내 계약</h2>
          <RouterLink :to="{ name: 'leases' }">전체 보기</RouterLink>
        </div>
        <ResourceState v-if="loading || error" :loading="loading" :error="error" @retry="reload" />
        <p v-else-if="!leases.length" class="muted">등록된 계약이 없어요.</p>
        <article
          v-for="lease in (leases || []).slice(0, 3)"
          :key="lease.leaseId"
          class="profile-lease"
        >
          <h3>{{ homeName(lease.homeCard) }}</h3>
          <p class="muted">
            {{ displayDate(lease.currentTerms.startDate) }} –
            {{ displayDate(lease.currentTerms.endDate) }}
          </p>
          <p>보증금 {{ won(lease.currentTerms.deposit) }} · 미반환액 {{ won(lease.remaining) }}</p>
          <RouterLink :to="{ name: 'lease-detail', params: { leaseId: lease.leaseId } }"
            >계약 상세 →</RouterLink
          >
        </article>
      </section>
    </div>
  </section>
</template>

<style scoped>
.profile-layout {
  display: grid;
  grid-template-columns: 252px minmax(0, 1fr);
  gap: 32px;
  margin-top: 24px;
}
.profile-card {
  --avatar-size: 48px;
  align-self: start;
}
.profile-card h2 {
  margin-top: 8px;
  overflow-wrap: anywhere;
}
.profile-lease {
  display: grid;
  gap: 6px;
  border-bottom: 1px solid var(--border);
  padding-bottom: 16px;
}
.profile-actions {
  display: grid;
  justify-items: start;
  border-top: 1px solid var(--border);
  margin-top: 16px;
  padding-top: 4px;
}
.profile-actions a,
.profile-actions button {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  padding: 0;
  border: 0;
  background: none;
}
@media (max-width: 720px) {
  .profile-layout {
    grid-template-columns: 1fr;
    gap: 24px;
  }
}
</style>
