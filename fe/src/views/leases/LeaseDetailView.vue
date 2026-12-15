<script setup>
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { deleteLease, getLease } from '../../api/leases.js'
import ConfirmDialog from '../../components/common/ConfirmDialog.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import RefundHistory from '../../components/leases/RefundHistory.vue'
import { useResource } from '../../composables/useResource.js'
import { consultationDemoEnabled } from '../../consultations/demo.js'
import { checkLabels, displayDate, homeName, won } from '../../utils/lease.js'

const route = useRoute()
const router = useRouter()
const { data: lease, loading, error, reload } = useResource(getLease, () => route.params.leaseId)
const dialog = ref(null)
const deleting = ref(false)
const deleteError = ref('')
const checks = computed(() =>
  Object.fromEntries(
    (lease.value?.checks ?? []).map((check) => [check.checkType, check.confirmedDate]),
  ),
)

function confirmDelete() {
  deleteError.value = ''
  dialog.value.open()
}

async function remove() {
  if (deleting.value) return
  deleting.value = true
  deleteError.value = ''
  try {
    await deleteLease(lease.value.leaseId)
    dialog.value?.close()
    await router.replace({ name: 'leases' })
  } catch (failure) {
    deleteError.value = failure.message
  } finally {
    deleting.value = false
  }
}
</script>

<template>
  <section class="page page-detail" aria-labelledby="lease-detail-title">
    <p class="breadcrumb"><RouterLink :to="{ name: 'leases' }">내 계약</RouterLink></p>
    <h1 id="lease-detail-title">내 계약 상세</h1>
    <ResourceState
      v-if="loading || error"
      :loading="loading"
      :error="error"
      back="/leases"
      @retry="reload"
    />
    <div v-else class="detail-content">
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
          <RouterLink
            :to="{ name: 'lease-edit', params: { leaseId: lease.leaseId } }"
            aria-label="계약 조건 수정"
            >수정</RouterLink
          >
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
            <dd>{{ displayDate(lease.currentTerms.endDate) }}</dd>
          </div>
        </dl>
      </section>
      <section>
        <div class="section-heading">
          <h2>입주 체크</h2>
          <RouterLink
            :to="{ name: 'lease-checks', params: { leaseId: lease.leaseId } }"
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
      <section v-if="lease.versions.length > 1">
        <h2>계약 이력</h2>
        <dl class="detail-rows">
          <div v-for="version in lease.versions" :key="version.leaseVersionId">
            <dt>{{ version.versionNo }}차 계약</dt>
            <dd>{{ displayDate(version.startDate) }} – {{ displayDate(version.endDate) }}</dd>
          </div>
        </dl>
      </section>
      <RefundHistory :lease="lease" @changed="reload" />
      <div class="button-row">
        <RouterLink
          v-if="lease.remaining > 0"
          class="button button-secondary"
          :to="{ name: 'refund-new', params: { leaseId: lease.leaseId } }"
          >반환금 기록</RouterLink
        >
        <RouterLink
          v-if="consultationDemoEnabled"
          class="button button-primary"
          :to="{ name: 'consultation-new', params: { leaseId: lease.leaseId } }"
          >반환 상담</RouterLink
        >
        <button v-else class="button button-outline" type="button" disabled>
          반환 상담 준비 중
        </button>
      </div>
      <details class="lease-management">
        <summary>계약 관리</summary>
        <button class="button button-danger" type="button" @click="confirmDelete">계약 삭제</button>
      </details>
      <ConfirmDialog
        ref="dialog"
        title="계약을 삭제할까요?"
        confirm-label="계약 삭제"
        :pending="deleting"
        :error="deleteError"
        @confirm="remove"
      >
        <p>삭제하면 내 계약 목록과 계약 상세에서 이 계약을 볼 수 없어요.</p>
      </ConfirmDialog>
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
.lease-management {
  text-align: center;
}
.lease-management summary {
  cursor: pointer;
  color: var(--primary-text);
  padding-block: 10px;
}
</style>
