<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { listConsultations } from '../../api/consultations.js'
import { getLease } from '../../api/leases.js'
import ContractDocuments from '../../components/leases/ContractDocuments.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import RefundHistory from '../../components/leases/RefundHistory.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDateTime, judgementLabels, statusLabels } from '../../utils/consultation.js'
import { checkLabels, dDayLabel, daysUntil, displayDate, homeName, won } from '../../utils/lease.js'

const route = useRoute()
const { data: lease, loading, error, reload } = useResource(getLease, () => route.params.leaseId)
const {
  data: consultations,
  loading: consultationsLoading,
  error: consultationsError,
  reload: reloadConsultations,
} = useResource(listConsultations, () => route.params.leaseId)
const pendingCase = computed(() =>
  consultations.value?.[0]?.status === 'NEEDS_INFO' ? consultations.value[0] : null,
)
const daysLeft = computed(() => (lease.value ? daysUntil(lease.value.currentTerms.endDate) : null))
const checks = computed(() =>
  Object.fromEntries(
    (lease.value?.checks ?? []).map((check) => [check.checkType, check.confirmedDate]),
  ),
)
</script>

<template>
  <section class="page page-detail" aria-labelledby="lease-detail-title">
    <p class="breadcrumb"><RouterLink :to="{ name: 'leases' }">내 계약</RouterLink></p>
    <h1 id="lease-detail-title"><span class="subject-highlight">내 계약</span> 상세</h1>
    <ResourceState
      :has-content="Boolean(lease)"
      skeleton="lease-detail"
      :loading="loading"
      :error="error"
      back="/leases"
      @retry="reload"
    />
    <div v-skeleton="loading" v-if="lease && !error" class="detail-content">
      <p class="muted page-intro">
        <RouterLink
          v-if="!lease.homeCard?.deleted && lease.homeCard?.homeCardId"
          :to="{ name: 'home-leases', params: { homeCardId: lease.homeCard.homeCardId } }"
          >{{ homeName(lease.homeCard) }}</RouterLink
        >
        <template v-else>{{ homeName(lease.homeCard) }} · 삭제된 집 카드</template>
      </p>
      <dl class="remaining-amount">
        <dt class="muted">미반환 보증금</dt>
        <dd>{{ won(lease.remaining) }}</dd>
      </dl>
      <section>
        <div class="section-heading">
          <h2>현재 계약</h2>
          <span class="heading-links">
            <RouterLink
              :to="{ name: 'lease-edit', params: { leaseId: lease.leaseId } }"
              aria-label="계약 조건 수정"
              >수정</RouterLink
            >
          </span>
        </div>
        <dl class="detail-rows">
          <div>
            <dt>보증금</dt>
            <dd>{{ won(lease.currentTerms.deposit) }}</dd>
          </div>
          <div>
            <dt>돌려받은 금액</dt>
            <dd>{{ won(lease.totalRefunded) }}</dd>
          </div>
          <div>
            <dt>월세</dt>
            <dd>{{ won(lease.currentTerms.monthlyRent) }}</dd>
          </div>
          <div>
            <dt>계약 시작일</dt>
            <dd>{{ displayDate(lease.currentTerms.startDate) }}</dd>
          </div>
          <div>
            <dt>계약 종료일</dt>
            <dd>
              {{ displayDate(lease.currentTerms.endDate) }}
              <span class="d-day" :class="{ 'd-day-soon': daysLeft >= 0 && daysLeft <= 60 }">{{
                dDayLabel(daysLeft)
              }}</span>
            </dd>
          </div>
        </dl>
      </section>
      <section>
        <div class="section-heading">
          <h2>입주 체크</h2>
          <RouterLink
            :to="{ name: 'lease-checks-edit', params: { leaseId: lease.leaseId } }"
            aria-label="입주 체크 수정"
            >수정</RouterLink
          >
        </div>
        <dl class="detail-rows">
          <div v-for="(label, type) in checkLabels" :key="type">
            <dt>{{ label }}</dt>
            <dd>{{ displayDate(checks[type]) }}</dd>
          </div>
        </dl>
      </section>
      <ContractDocuments />
      <RefundHistory :lease="lease" @changed="reload" />
      <section aria-labelledby="consultations-title">
        <h2 id="consultations-title">반환 상담 기록</h2>
        <ResourceState
          :has-content="Boolean(consultations)"
          skeleton="records"
          :loading="consultationsLoading"
          :error="consultationsError"
          @retry="reloadConsultations"
        />
        <p
          v-skeleton="consultationsLoading"
          v-if="consultations && !consultationsError && !consultations.length"
          class="muted"
        >
          아직 상담 기록이 없어요.
        </p>
        <ul
          v-skeleton="consultationsLoading"
          v-if="consultations && !consultationsError && !!consultations.length"
          class="consultation-list"
        >
          <li v-for="item in consultations" :key="item.caseId">
            <RouterLink :to="{ name: 'consultation-case', params: { caseId: item.caseId } }">
              {{
                item.status === 'COMPLETED' && item.judgement
                  ? judgementLabels[item.judgement]
                  : statusLabels[item.status]
              }}
            </RouterLink>
            <small class="muted">{{ displayDateTime(item.createdAt) }}</small>
          </li>
        </ul>
      </section>
      <div class="button-row">
        <RouterLink
          v-if="lease.remaining > 0"
          class="button button-secondary"
          :to="{ name: 'refund-new', params: { leaseId: lease.leaseId } }"
          >반환금 기록</RouterLink
        >
        <RouterLink
          class="button button-primary"
          :to="
            pendingCase
              ? { name: 'consultation-case', params: { caseId: pendingCase.caseId } }
              : { name: 'consultation-new', params: { leaseId: lease.leaseId } }
          "
          >{{ pendingCase ? '반환 상담 이어가기' : '반환 상담' }}</RouterLink
        >
      </div>
      <details v-if="lease.versions.length > 1" class="contract-history">
        <summary>계약 이력 {{ lease.versions.length }}건</summary>
        <dl v-for="version in lease.versions" :key="version.leaseVersionId" class="detail-rows">
          <div>
            <dt>{{ version.versionNo }}차 계약</dt>
            <dd>
              {{ displayDate(version.startDate) }} – {{ displayDate(version.endDate) }}<br />보증금
              {{ won(version.deposit) }} · 월세 {{ won(version.monthlyRent) }}
            </dd>
          </div>
        </dl>
      </details>
      <details class="lease-management">
        <summary>계약 관리</summary>
        <RouterLink
          class="management-row"
          :to="{ name: 'lease-renew', params: { leaseId: lease.leaseId } }"
        >
          <svg aria-hidden="true" viewBox="0 0 24 24">
            <path d="M20 5v5h-5M4 19v-5h5M20 10a8.2 8.2 0 0 0-15-2m-1 6a8.2 8.2 0 0 0 15 2" />
          </svg>
          <span>계약 갱신<small>새 계약 기간과 보증금, 월세를 등록해요.</small></span>
        </RouterLink>
        <RouterLink
          class="management-row remove"
          :to="{ name: 'lease-delete', params: { leaseId: lease.leaseId } }"
        >
          <svg aria-hidden="true" viewBox="0 0 24 24">
            <path d="M3 6h18M9 6V3h6v3M6 6l1 14a1 1 0 0 0 1 1h8a1 1 0 0 0 1-1l1-14M10 10v7m4-7v7" />
          </svg>
          <span>계약 삭제<small>삭제하면 반환·상담 기록을 볼 수 없어요.</small></span>
        </RouterLink>
      </details>
    </div>
  </section>
</template>

<style scoped>
.detail-content {
  display: grid;
  gap: 24px;
}
.detail-content .page-intro {
  margin-bottom: 0;
}
.detail-content section + section {
  border-top: 1px solid var(--border);
  padding-top: 20px;
}
.remaining-amount dd {
  font-size: clamp(28px, 6vw, 40px);
  font-weight: 700;
  overflow-wrap: anywhere;
}
.heading-links {
  display: inline-flex;
  gap: 16px;
}
.d-day {
  margin-left: 6px;
  color: var(--muted);
  font-size: 14px;
}
.d-day-soon {
  color: var(--primary-text);
}
.consultation-list {
  display: grid;
  gap: 4px;
  margin: 8px 0 0;
  padding: 0;
  list-style: none;
}
.consultation-list li {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
  min-height: 44px;
}
.lease-management {
  border: 1px solid var(--border);
  border-radius: 16px;
  overflow: hidden;
}
.lease-management summary,
.management-row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px clamp(14px, 3vw, 22px);
  color: var(--text);
  font-weight: 600;
  text-decoration: none;
  cursor: pointer;
  outline-offset: -3px;
}
.lease-management summary::-webkit-details-marker {
  display: none;
}
.lease-management summary::after,
.management-row::after {
  content: '';
  flex: none;
  width: 8px;
  height: 8px;
  margin: 0 4px 0 auto;
  border: solid var(--muted);
  border-width: 0 1.6px 1.6px 0;
  transform: rotate(-45deg);
}
.lease-management summary::after {
  transform: translateY(-2px) rotate(45deg);
}
.lease-management[open] summary::after {
  transform: translateY(2px) rotate(225deg);
}
.management-row {
  border-top: 1px solid var(--border);
}
.management-row svg {
  width: 21px;
  flex: none;
  stroke: var(--primary-text);
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
  fill: none;
}
.management-row.remove {
  color: var(--danger);
}
.management-row.remove svg {
  stroke: currentColor;
}
.management-row small {
  display: block;
  margin-top: 3px;
  color: var(--muted);
  font-size: 14px;
  font-weight: 400;
  word-break: keep-all;
}
@media (hover: hover) {
  .lease-management summary:hover,
  .management-row:hover {
    background: #f7f9fc;
  }
  .management-row.remove:hover {
    background: #fff8f7;
  }
}
@media (prefers-reduced-motion: no-preference) {
  .lease-management summary::after {
    transition: transform 200ms ease;
  }
  .management-row {
    transition: background-color 160ms ease;
  }
  .lease-management[open] .management-row {
    animation: expand-row 200ms ease-out backwards;
  }
  .lease-management[open] .remove {
    animation-delay: 40ms;
  }
  @keyframes expand-row {
    from {
      opacity: 0;
      transform: translateY(-4px);
    }
  }
}
.detail-content .page-intro a {
  color: var(--muted);
  font-weight: 400;
  text-decoration: none;
}
</style>
