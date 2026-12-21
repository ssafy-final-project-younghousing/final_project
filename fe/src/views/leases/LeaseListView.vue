<script setup>
import { computed, ref } from 'vue'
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
  (id, signal) => (auth.user ? listLeases(signal, id) : Promise.resolve([])),
  () => [homeCardId.value, auth.user?.userId],
)
const leases = computed(() =>
  (data.value || []).toSorted((a, b) =>
    a.currentTerms.endDate.localeCompare(b.currentTerms.endDate),
  ),
)
const showPreviewDetail = ref(false)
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
      <section v-else class="stack lease-empty-grid">
        <div class="panel stack">
          <span class="eyebrow">{{ auth.user ? '첫 계약 시작하기' : '비로그인 둘러보기' }}</span>
          <h2>{{ auth.user ? '등록된 계약이 없어요' : '계약과 입주 일정을 한눈에 관리해요' }}</h2>
          <p class="muted">
            집 카드에 계약을 등록하면 입주 체크리스트, 만료 전 알림, 보증금 반환 기록까지 한곳에서 이어서 관리할 수 있어요.
          </p>
          <div class="housing-inline-actions">
            <RouterLink v-if="auth.user" class="button button-primary" :to="registerRoute"
              >첫 계약 등록하기</RouterLink
            >
            <RouterLink v-else class="button button-primary" :to="{ name: 'login' }"
              >로그인하고 계약 등록하기</RouterLink
            >
          </div>
        </div>
        <aside class="panel stack lease-preview-card" aria-label="계약 관리 화면 예시">
          <div class="section-heading">
            <span class="preview-badge">예시 미리보기</span>
            <span class="muted housing-caption">만료 D-84</span>
          </div>
          <h3>봉천역 오피스텔 (예시)</h3>
          <p class="muted housing-caption">서울 관악구 · 보증금 2,000만 원 · 월세 45만 원</p>
          <dl class="detail-rows">
            <div>
              <dt>계약 기간</dt>
              <dd>2025.03.15 – 2027.03.14</dd>
            </div>
            <div>
              <dt>입주 체크</dt>
              <dd>확정일자 · 전입신고 확인 완료</dd>
            </div>
            <div>
              <dt>보증금 상태</dt>
              <dd>만료 전 반환 일정 관리 중</dd>
            </div>
          </dl>
          <div class="housing-inline-actions">
            <button
              type="button"
              class="button button-outline"
              @click="showPreviewDetail = !showPreviewDetail"
            >
              {{ showPreviewDetail ? '미리보기 접기' : '입주 체크 미리보기' }}
            </button>
            <RouterLink class="button button-secondary" :to="{ name: 'lease-new' }">
              계약 등록 화면 보기
            </RouterLink>
          </div>
          <div v-if="showPreviewDetail" class="stack preview-detail-box">
            <strong>입주 체크리스트 (예시)</strong>
            <ul class="preview-checklist">
              <li class="done">✓ 전입신고 완료 (2025.03.15)</li>
              <li class="done">✓ 확정일자 부여 확인</li>
              <li class="done">✓ 입주 시 하자·계량기 사진 촬영</li>
              <li>○ 만료 2개월 전 갱신/퇴거 통지</li>
              <li>○ 퇴거 정산 및 보증금 반환 확인</li>
            </ul>
          </div>
        </aside>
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
.lease-empty-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 20px;
  align-items: stretch;
}
.lease-preview-card {
  background: #f8fafd;
  border-style: dashed;
}
.preview-badge {
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--primary-text);
  font-size: 12px;
  font-weight: 700;
}
.preview-detail-box {
  padding-top: 12px;
  border-top: 1px dashed var(--border);
  font-size: 14px;
}
.preview-checklist {
  list-style: none;
  padding: 0;
  margin: 0;
  display: grid;
  gap: 8px;
  color: var(--muted);
}
.preview-checklist li.done {
  color: var(--text);
  font-weight: 600;
}
@media (max-width: 720px) {
  .lease-list-layout,
  .lease-empty-grid {
    grid-template-columns: 1fr;
  }
}
</style>
