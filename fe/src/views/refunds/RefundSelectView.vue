<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { listLeases } from '../../api/leases.js'
import { useAuthStore } from '../../stores/auth.js'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDate, homeName, won } from '../../utils/lease.js'
const auth = useAuthStore(),
  selectedId = ref(null),
  choosing = ref(false)
const {
  data: leases,
  loading,
  error,
  reload,
} = useResource(
  (_, signal) => (auth.user ? listLeases(signal) : Promise.resolve([])),
  () => auth.user?.userId,
)
const selected = computed(
  () => leases.value?.find((lease) => lease.leaseId === selectedId.value) || leases.value?.[0],
)
</script>
<template>
  <section class="page page-form">
    <h1>어느 계약의 보증금이 궁금한가요?</h1>
    <p class="muted page-intro">등록한 계약과 반환 기록을 확인하고 상담을 이어가요.</p>
    <ResourceState
      :has-content="Boolean(leases)"
      skeleton="refund-select"
      :loading="loading"
      :error="error"
      @retry="reload"
    />
    <div
      v-skeleton="loading"
      v-if="leases && !error && !leases?.length"
      class="stack empty-contract"
    >
      <h2>{{ auth.user ? '선택할 계약이 없어요' : '로그인하고 계약을 연결해 주세요' }}</h2>
      <p class="muted">보증금 반환을 관리하려면 먼저 저장한 집에 계약을 등록하세요.</p>
      <div class="flow-actions">
        <RouterLink
          class="button button-primary"
          :to="auth.user ? { name: 'saved-homes', query: { for: 'lease' } } : { name: 'login' }"
          >{{ auth.user ? '집 선택하기' : '로그인하기' }}</RouterLink
        >
      </div>
    </div>
    <div v-skeleton="loading" v-if="leases && !error && !!leases?.length" class="stack">
      <article :key="selected.leaseId" class="selected-contract stack">
        <h2>{{ homeName(selected.homeCard) }}</h2>
        <strong class="selected-amount">미반환 보증금 {{ won(selected.remaining) }}</strong>
        <p class="muted">
          {{ displayDate(selected.currentTerms.startDate) }} –
          {{ displayDate(selected.currentTerms.endDate) }}
        </p>
        <div class="button-row">
          <button
            v-if="leases.length > 1"
            type="button"
            class="button button-secondary"
            @click="choosing = !choosing"
          >
            다른 계약 선택</button
          ><RouterLink
            class="button button-primary"
            :to="{ name: 'consultation-new', params: { leaseId: selected.leaseId } }"
            >이 계약으로 반환 상담</RouterLink
          >
        </div>
        <RouterLink :to="{ name: 'lease-detail', params: { leaseId: selected.leaseId } }"
          >계약·반환 기록 확인 →</RouterLink
        >
      </article>
      <fieldset v-if="choosing" class="contract-choices">
        <legend>상담할 계약</legend>
        <label v-for="lease in leases" :key="lease.leaseId"
          ><input
            v-model="selectedId"
            type="radio"
            :value="lease.leaseId"
            @change="choosing = false"
          /><span
            >{{ homeName(lease.homeCard) }}<small>미반환 {{ won(lease.remaining) }}</small></span
          ></label
        >
      </fieldset>
      <section class="preparation">
        <h2>상담 전에 준비해 주세요</h2>
        <ul>
          <li>계약 내용 · 반환 예정일</li>
          <li>실제 입금 기록 · 임대인과의 대화</li>
        </ul>
        <p class="muted">다른 계약의 상담이 필요하다면 새 계약을 등록하세요.</p>
        <RouterLink class="text-action" :to="{ name: 'saved-homes', query: { for: 'lease' } }"
          >새 계약 등록 →</RouterLink
        >
      </section>
    </div>
  </section>
</template>
<style scoped>
.selected-contract {
  padding: 28px;
  border-radius: 18px;
  background: var(--primary-soft);
}
.selected-amount {
  font-size: 24px;
  overflow-wrap: anywhere;
}
.selected-contract .button-row {
  margin: 0;
  padding-top: 8px;
  border: 0;
}
.selected-contract > a {
  font-size: 14px;
}
.preparation {
  border-top: 1px solid var(--border);
  padding-top: 24px;
  margin-top: 12px;
}
.preparation ul {
  padding-left: 20px;
  color: var(--muted);
  line-height: 2;
}
.preparation p {
  margin-bottom: 12px;
}
.contract-choices {
  border: 0;
  padding: 0;
  margin: 8px 0;
  display: grid;
  gap: 8px;
}
.contract-choices label {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid var(--border);
}
.contract-choices small {
  display: block;
  color: var(--muted);
  margin-top: 5px;
}
@media (max-width: 720px) {
  .selected-contract {
    padding: 20px;
  }
  .selected-contract .button-row {
    flex-wrap: wrap;
  }
}
</style>
