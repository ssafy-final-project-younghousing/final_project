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
    <ResourceState :has-content="Boolean(lease)" skeleton="lease-detail"

      :loading="loading"
      :error="error"
      back="/leases"
      @retry="reload"
    />
    <div v-skeleton="loading" v-if="(lease) && !(error)" class="detail-content">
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
        <ResourceState :has-content="Boolean(consultations)" skeleton="records"

          :loading="consultationsLoading"
          :error="consultationsError"
          @retry="reloadConsultations"
        />
        <p v-skeleton="consultationsLoading" v-if="(consultations) && !(consultationsError) && (!consultations.length)" class="muted">아직 상담 기록이 없어요.</p>
        <ul v-skeleton="consultationsLoading" v-if="(consultations) && !(consultationsError) && !(!consultations.length)" class="consultation-list">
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
          :to="{ name: 'consultation-new', params: { leaseId: lease.leaseId } }"
          >반환 상담</RouterLink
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
          class="button button-secondary"
          :to="{ name: 'lease-renew', params: { leaseId: lease.leaseId } }"
          >계약 갱신</RouterLink
        ><RouterLink
          class="button button-danger"
          :to="{ name: 'lease-delete', params: { leaseId: lease.leaseId } }"
          >계약 삭제</RouterLink
        >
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
  text-align: center;
}
.lease-management summary {
  cursor: pointer;
  color: var(--primary-text);
  padding-block: 10px;
}
</style>

<style scoped>
.detail-content .page-intro a {
  color: var(--muted);
  font-weight: 400;
  text-decoration: none;
}
</style>
