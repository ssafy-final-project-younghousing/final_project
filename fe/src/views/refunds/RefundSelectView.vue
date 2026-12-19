<script setup>
import { ref } from 'vue'
import { RouterLink } from 'vue-router'
import { listLeases } from '../../api/leases.js'
import { useAuthStore } from '../../stores/auth.js'
import ResourceState from '../../components/common/ResourceState.vue'
import { useResource } from '../../composables/useResource.js'
import { displayDate, homeName, won } from '../../utils/lease.js'

const auth = useAuthStore()
const showConsultPreview = ref(false)
const { data: leases, loading, error, reload } = useResource(
  (_, signal) => (auth.user ? listLeases(signal) : Promise.resolve([])),
  () => auth.user?.userId,
)
</script>

<template>
  <section class="page page-form" aria-labelledby="refund-select-title">
    <h1 id="refund-select-title">보증금 반환 상담</h1>
    <p class="muted page-intro">반환 기록과 상담을 이어갈 계약을 선택해 주세요.</p>
    <ResourceState v-if="loading || error" :loading="loading" :error="error" @retry="reload" />
    <div v-else-if="!leases.length" class="stack">
      <div class="panel stack">
        <span class="eyebrow">{{ auth.user ? '반환 상담 시작하기' : '비로그인 둘러보기' }}</span>
        <h2>{{ auth.user ? '선택할 계약이 없어요' : '보증금 반환, 차근차근 기록하고 상담해요' }}</h2>
        <p class="muted">
          {{
            auth.user
              ? '보증금 반환을 관리하려면 먼저 계약을 등록해 주세요.'
              : '로그인하고 계약을 등록하면 미반환 보증금 기록과 주택임대차보호법·판례 기반 AI 상담을 받을 수 있어요.'
          }}
        </p>
        <RouterLink
          class="button button-primary"
          :to="auth.user ? { name: 'leases' } : { name: 'login' }"
          >{{ auth.user ? '내 계약으로 이동' : '로그인하고 이용하기' }}</RouterLink
        >
      </div>
      <aside class="panel stack refund-preview" aria-label="보증금 반환 상담 예시">
        <div class="section-heading">
          <span class="preview-badge">예시 미리보기</span>
          <span class="muted housing-caption">법령·판례 근거 상담</span>
        </div>
        <h3>봉천역 오피스텔 · 미반환액 2,000만 원 (예시)</h3>
        <p class="muted housing-caption">
          만료일 경과 후 반환 지연 시 필요한 사실 정리, 내용증명·임차권등기명령 절차를 단계별로 안내해요.
        </p>
        <button
          type="button"
          class="button button-outline"
          @click="showConsultPreview = !showConsultPreview"
        >
          {{ showConsultPreview ? '미리보기 접기' : 'AI 반환 상담 화면 미리보기' }}
        </button>
        <div v-if="showConsultPreview" class="stack consult-preview-box">
          <div class="consult-q">만료일이 지났는데 보증금 2,000만 원을 못 돌려받았어요.</div>
          <div class="consult-a">
            <strong>법령·판례 근거 안내 (예시)</strong>
            <p>
              1. <strong>내용증명 발송</strong>: 계약 종료 사실과 반환 요청 기한을 명시해 증거를 남깁니다.<br />
              2. <strong>임차권등기명령 신청</strong> (주택임대차보호법 제3조의3): 이사 전 대항력과 우선변제권을 유지하기 위해 관할 법원에 신청할 수 있습니다.<br />
              3. <strong>지급명령 · 보증금반환청구소송</strong>: 지연이자(연 12% 등)와 함께 청구 절차를 진행합니다.
            </p>
          </div>
        </div>
      </aside>
    </div>
    <div v-else class="stack">
      <RouterLink
        v-for="lease in leases"
        :key="lease.leaseId"
        class="panel refund-lease"
        :to="{ name: 'lease-detail', params: { leaseId: lease.leaseId } }"
      >
        <div>
          <h2>{{ homeName(lease.homeCard) }}</h2>
          <p class="muted">
            {{ displayDate(lease.currentTerms.startDate) }} –
            {{ displayDate(lease.currentTerms.endDate) }}
          </p>
        </div>
        <strong>미반환액 {{ won(lease.remaining) }} <span aria-hidden="true">→</span></strong>
      </RouterLink>
    </div>
  </section>
</template>

<style scoped>
.refund-lease {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
  color: var(--text);
  text-decoration: none;
}
.refund-lease:hover {
  border-color: var(--primary);
}
.refund-lease p {
  font-size: 14px;
}
.refund-lease strong {
  overflow-wrap: anywhere;
}
.refund-preview {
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
.consult-preview-box {
  padding-top: 12px;
  border-top: 1px dashed var(--border);
  font-size: 14px;
}
.consult-q {
  justify-self: end;
  padding: 10px 14px;
  border-radius: 14px;
  background: var(--primary);
  color: #ffffff;
}
.consult-a {
  padding: 14px 16px;
  border-radius: 14px;
  background: #ffffff;
  border: 1px solid var(--border);
  display: grid;
  gap: 8px;
  line-height: 1.6;
}
@media (max-width: 520px) {
  .refund-lease {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
