<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { ref } from 'vue'
import { useRoute } from 'vue-router'
import { housingAnalysis } from '../../api/housing.js'
import { createRequestKeys } from '../../api/requestKeys.js'
import ResourceState from '../../components/common/ResourceState.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
const route = useRoute(),
  question = ref(''),
  busy = ref(false),
  error = ref(null),
  answer = ref(null),
  keyFor = createRequestKeys()
async function send() {
  if (busy.value || !question.value.trim()) return
  busy.value = true
  answer.value = null
  error.value = null
  try {
    const json = { focusQuestion: question.value.trim() }
    answer.value = await housingAnalysis(route.params.homeCardId, json, keyFor(json))
  } catch (e) {
    error.value = e
  } finally {
    busy.value = false
  }
}
</script>
<template>
  <section class="page page-form housing-page">
    <PageHeading
      title="주거비 상담"
      description="저장한 조건과 계산 근거를 바탕으로 궁금한 점을 확인하세요."
      :back="{ name: 'home-detail', params: { homeCardId: route.params.homeCardId } }"
    />
    <div class="housing-burden-result">월세·관리비·대출 납입액을 나누어 살펴볼까요?</div>
    <ResourceState skeleton="answer" :loading="busy" :has-content="Boolean(answer)" :error="error" label="저장한 계산과 주변 거래를 확인하고 있어요." @retry="send" />
    <div v-skeleton="busy" v-if="answer" class="stack" aria-live="polite">
      <p v-if="answer.reason">{{ answer.reason }}</p>
      <p v-for="text in [...(answer.pros || []), ...(answer.cautions || [])]" :key="text">
        {{ text }}
      </p>
      <template v-if="answer.preContractChecklist?.length">
        <h2>계약 전 확인할 사항</h2>
        <ul>
          <li v-for="item in answer.preContractChecklist" :key="item">{{ item }}</li>
        </ul>
      </template>
      <p v-if="answer.disclaimer" class="muted">{{ answer.disclaimer }}</p>
    </div>
    <div class="housing-inline-actions">
      <button class="button button-secondary" @click="question = '월 부담 계산 근거를 알려주세요'">
        계산 근거</button
      ><button
        class="button button-secondary"
        @click="question = '지원 정책과 함께 비교하고 싶어요'"
      >
        지원 정책
      </button>
    </div>
    <form class="housing-chat-input" @submit.prevent="send">
      <label class="visually-hidden" for="housing-question">질문</label
      ><input
        id="housing-question"
        v-model="question"
        maxlength="500"
        required
        placeholder="궁금한 내용을 입력하세요"
      /><button class="button button-primary" :disabled="busy || !question.trim()">보내기</button>
    </form>
  </section>
</template>
