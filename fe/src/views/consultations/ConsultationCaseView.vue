<script setup>
import { ref, watch, watchEffect } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { analyzeDemoCase, readDemoCase } from '../../consultations/demo.js'
import { useAuthStore } from '../../stores/auth.js'
import { displayDate, won } from '../../utils/lease.js'

const route = useRoute()
const auth = useAuthStore()
const answer = ref('')
const record = ref(null)

function read() {
  record.value = readDemoCase(route.params.caseId, auth.sessionVersion)
}

function analyze() {
  record.value = analyzeDemoCase(route.params.caseId, auth.sessionVersion)
}

watch(() => [route.params.caseId, auth.sessionVersion], read, { immediate: true })
watchEffect((onCleanup) => {
  if (record.value?.status !== 'ANALYZING') return
  const timer = setTimeout(read, Math.max(1, record.value.readyAt - Date.now()))
  onCleanup(() => clearTimeout(timer))
})
</script>

<template>
  <section class="page page-detail" aria-labelledby="case-title">
    <p class="breadcrumb"><RouterLink :to="{ name: 'refunds' }">반환 상담</RouterLink></p>
    <h1 id="case-title">보증금 반환 상담</h1>
    <div v-if="!record" class="panel stack">
      <h2>상담 화면을 열 수 없어요</h2>
      <RouterLink class="button button-secondary" :to="{ name: 'refunds' }"
        >계약 다시 선택</RouterLink
      >
    </div>
    <template v-else>
      <p class="notice page-intro">개발용 예시 응답입니다. 실제 상담 결과는 제공되지 않아요.</p>
      <form v-if="record.status === 'NEEDS_INFO'" class="panel stack" @submit.prevent="analyze">
        <h2>추가 정보를 확인해요</h2>
        <label class="select-field">
          등기사항증명서에서 권리 설정일을 확인했나요?
          <select v-model="answer" required>
            <option disabled value="">선택해 주세요</option>
            <option value="YES">확인했어요</option>
            <option value="UNKNOWN">모름</option>
          </select>
        </label>
        <button class="button button-primary" type="submit">답변 제출</button>
      </form>
      <section
        v-else-if="record.status === 'ANALYZING'"
        class="panel stack"
        role="status"
        aria-live="polite"
      >
        <h2>계약과 근거를 함께 확인하고 있어요</h2>
        <p class="muted">잠시만 기다려 주세요.</p>
      </section>
      <section v-else-if="record.status === 'FAILED'" class="panel stack">
        <h2>상담을 마치지 못했어요</h2>
        <button class="button button-primary" type="button" @click="analyze">다시 시도</button>
      </section>
      <section v-else class="panel stack">
        <h2>추가 확인이 필요해요</h2>
        <dl class="detail-rows">
          <div>
            <dt>입력한 퇴거일</dt>
            <dd>{{ displayDate(record.movedOutOn) }}</dd>
          </div>
          <div>
            <dt>미반환액</dt>
            <dd>{{ won(record.remaining) }}</dd>
          </div>
        </dl>
        <p class="muted">계약 상세에서 입주 체크, 반환 내역과 미반환액을 확인할 수 있어요.</p>
        <RouterLink
          class="button button-primary"
          :to="{ name: 'lease-detail', params: { leaseId: record.leaseId } }"
          >계약 상세로 돌아가기</RouterLink
        >
      </section>
    </template>
  </section>
</template>
