<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed } from 'vue'
import { RouterLink } from 'vue-router'
import { listPolicyBookmarks } from '../../api/support.js'
import { listHomes } from '../../api/housing.js'
import { listLeases } from '../../api/leases.js'
import { listConsultations } from '../../api/consultations.js'
import HomeCard from '../../components/housing/HomeCard.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import UserAvatar from '../../components/common/UserAvatar.vue'
import { useResource } from '../../composables/useResource.js'
import { useAuthStore } from '../../stores/auth.js'
import { useHousingStore } from '../../stores/housing.js'
import { displayDate, homeName, won } from '../../utils/lease.js'
import { statusLabels } from '../../utils/consultation.js'
const auth = useAuthStore(),
  housing = useHousingStore()
const savedPolicies = useResource((_, signal) => listPolicyBookmarks(signal))
const homes = useResource((_, signal) => listHomes(signal))
const resource = useResource(async (_, signal) => {
  const leases = await listLeases(signal)
  const records = await Promise.all(
    leases
      .slice(0, 3)
      .map(async (lease) => ({ lease, cases: await listConsultations(lease.leaseId, signal) })),
  )
  return { leases, records }
})
const selectedHome = computed(
  () =>
    homes.data.value?.items?.find((home) => home.homeCardId === housing.selectedHomeId) ||
    homes.data.value?.items?.[0],
)
</script>
<template>
  <section v-if="auth.user" class="page page-wide">
    <h1>내 프로필</h1>
    <div class="profile-layout">
      <aside class="panel profile-card">
        <UserAvatar :user-id="auth.user.userId" :name="auth.user.nickname" :src="auth.user.profileImageUrl" />
        <h2>{{ auth.user.nickname }}님</h2>
        <p class="muted">내 정보와 주거 기록을 관리해요.</p>
        <nav class="profile-actions" aria-label="계정 관리">
          <RouterLink v-if="auth.user.nickname === '사용자'" to="/profile/edit?setup=1&redirect=/profile">닉네임 등록</RouterLink>
          <RouterLink v-else :to="{ name: 'profile-edit' }">내 정보 수정</RouterLink>
          <RouterLink :to="{ name: 'logout' }">로그아웃</RouterLink>
          <RouterLink class="danger" :to="{ name: 'withdraw' }">회원탈퇴</RouterLink>
        </nav>
      </aside>
      <div class="stack profile-content">
        <section class="stack">
          <div class="section-heading">
            <h2>내가 선택한 집</h2>
            <RouterLink :to="{ name: 'saved-homes' }">집 카드 관리 →</RouterLink>
          </div>
          <ResourceState :has-content="Boolean(selectedHome)" skeleton="home"
            :loading="homes.loading.value"
            :error="homes.error.value"
            @retry="homes.reload"
          />
          <HomeCard v-skeleton="homes.loading.value" v-if="selectedHome" :card="selectedHome" />
          <div v-else-if="!homes.loading.value && !homes.error.value" class="stack">
            <p class="muted">아직 저장한 집이 없어요.</p>
            <RouterLink class="button button-secondary" :to="{ name: 'home-new' }"
              >첫 집 카드 추가</RouterLink
            >
          </div>
          <RouterLink v-skeleton="homes.loading.value"
            v-if="selectedHome"
            class="text-action"
            :to="{ name: 'lease-new', query: { homeCardId: selectedHome.homeCardId } }"
            >이 집으로 새 계약 등록 →</RouterLink
          >
        </section>
        <section class="stack">
          <div class="section-heading">
            <h2>내 계약</h2>
            <RouterLink :to="{ name: 'leases' }">전체 보기</RouterLink>
          </div>
          <ResourceState :has-content="Boolean(resource.data.value)" skeleton="records"
            :loading="resource.loading.value"
            :error="resource.error.value"
            @retry="resource.reload"
          />
          <p v-skeleton="resource.loading.value" v-if="resource.data.value?.leases.length === 0" class="muted">등록된 계약이 없어요.</p>
          <article v-skeleton="resource.loading.value"
            v-for="lease in resource.data.value?.leases.slice(0, 3) || []"
            :key="lease.leaseId"
            class="profile-record"
          >
            <h3>{{ homeName(lease.homeCard) }}</h3>
            <p class="muted">
              {{ displayDate(lease.currentTerms.startDate) }} –
              {{ displayDate(lease.currentTerms.endDate) }}
            </p>
            <p>보증금 {{ won(lease.currentTerms.deposit) }} · 미반환 {{ won(lease.remaining) }}</p>
            <RouterLink :to="{ name: 'lease-detail', params: { leaseId: lease.leaseId } }"
              >계약 상세 →</RouterLink
            >
          </article>
        </section>
        <section class="support-note stack">
          <h2>지원 조건</h2>
          <p class="muted">소득 구간·무주택 여부를 보완하면 추천 근거가 더 명확해져요.</p>
          <RouterLink :to="{ name: 'support-profile' }">지원 조건 수정 →</RouterLink>
        </section>
        <section class="stack">
          <div class="section-heading">
            <h2>저장한 상담 정보</h2>
            <RouterLink :to="{ name: 'refunds' }">반환 상담 시작</RouterLink>
          </div>
          <ResourceState skeleton="records" :loading="resource.loading.value" :has-content="Boolean(resource.data.value)" :error="resource.error.value" @retry="resource.reload" />
          <p v-if="resource.data.value?.records.length === 0" class="muted">
            계약을 등록하면 상담 정보도 여기에서 관리할 수 있어요.
          </p>
          <article
            v-skeleton="resource.loading.value" v-for="record in resource.data.value?.records || []"
            :key="record.lease.leaseId"
            class="profile-record"
          >
            <h3>{{ homeName(record.lease.homeCard) }}</h3>
            <p class="muted">
              {{
                record.cases.length
                  ? statusLabels[record.cases[0].status]
                  : '아직 저장한 상담 정보가 없어요'
              }}
            </p>
            <RouterLink
              :to="{ name: 'consultation-info', params: { leaseId: record.lease.leaseId } }"
              >확인·수정하기 →</RouterLink
            >
          </article>
        </section>
        <section class="stack">
          <div class="section-heading">
            <h2>관심 정책</h2>
            <RouterLink :to="{ name: 'policies' }">정책 탐색</RouterLink>
          </div>
          <ResourceState :has-content="Boolean(savedPolicies.data.value)" skeleton="records"
            :loading="savedPolicies.loading.value"
            :error="savedPolicies.error.value"
            @retry="savedPolicies.reload"
          />
          <p v-skeleton="savedPolicies.loading.value" v-if="savedPolicies.data.value?.total === 0" class="muted">
            아직 저장한 정책이 없어요.
          </p>
          <RouterLink v-skeleton="savedPolicies.loading.value"
            v-for="policy in savedPolicies.data.value?.items || []"
            :key="policy.policyId"
            :to="{
              name: 'policy-detail',
              params: { policyId: policy.policyId },
              query: { version: policy.policyVersionId },
            }"
            >{{ policy.title }} →</RouterLink
          >
        </section>
      </div>
    </div>
  </section>
</template>
<style scoped>
.profile-layout {
  display: grid;
  grid-template-columns: 252px minmax(0, 1fr);
  gap: 32px;
  margin-top: 24px;
  align-items: start;
}
.profile-card {
  --avatar-size: 48px;
}
.profile-card h2 {
  margin-top: 12px;
  overflow-wrap: anywhere;
}
.profile-card p {
  margin-top: 7px;
}
.profile-actions {
  display: grid;
  border-top: 1px solid var(--border);
  margin-top: 20px;
  padding-top: 8px;
}
.profile-actions a {
  display: flex;
  align-items: center;
  min-height: 44px;
  text-decoration: none;
}
.danger {
  color: var(--danger);
}
.profile-content {
  gap: 32px;
}
.profile-record {
  display: grid;
  gap: 7px;
  padding: 0 0 20px;
  border-bottom: 1px solid var(--border);
}
.support-note {
  background: var(--primary-soft);
  padding: 24px;
  border-radius: 16px;
}
@media (max-width: 720px) {
  .profile-layout {
    grid-template-columns: 1fr;
    gap: 28px;
  }
  .profile-content {
    gap: 28px;
  }
}
</style>
