<script setup>
import QuestionFlow from '../../components/common/QuestionFlow.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, reactive, ref, watch } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import {
  getConsultation,
  listConsultations,
  saveConsultationFacts,
  startConsultation,
} from '../../api/consultations.js'
import { fieldError } from '../../api/http.js'
import { getLease } from '../../api/leases.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import UnsavedChangesDialog from '../../components/common/UnsavedChangesDialog.vue'
import { useResource } from '../../composables/useResource.js'
import { factValue } from '../../utils/consultation.js'
import { displayDate, homeName, won } from '../../utils/lease.js'
const route = useRoute(),
  router = useRouter()
const editing = computed(() => route.name === 'consultation-info')
const form = reactive({ moveOutDate: '', seniorRights: '', depositInsurance: '' })
const initial = ref(''),
  savedCase = ref(null),
  saved = ref(false)
const starting = ref(false),
  startError = ref(null)
const resource = useResource(
  async (key, signal) => {
    const lease = await getLease(key[0], signal)

    const items = await listConsultations(key[0], signal).catch((error) => {
      if (key[1] || signal.aborted) throw error
      return null
    })
    if (!items) return { lease, historyUnavailable: true }
    const selectedId = (key[1] && key[2]) || items[0]?.caseId
    const consultation = selectedId
      ? await getConsultation(selectedId, signal).catch((error) => {
          if (key[1] || signal.aborted) throw error
          return null
        })
      : null
    if (consultation && String(consultation.leaseId) !== String(lease.leaseId))
      throw new Error('이 계약의 상담 정보가 아니에요.')
    return { lease, consultation, historyUnavailable: Boolean(selectedId && !consultation) }
  },
  () => [route.params.leaseId, editing.value, route.query.caseId],
)
const lease = computed(() => resource.data.value?.lease)
const dirty = computed(() => Boolean(initial.value) && initial.value !== JSON.stringify(form))
const checks = computed(() =>
  Object.fromEntries(
    (lease.value?.checks || []).map((check) => [check.checkType, check.confirmedDate]),
  ),
)
watch(
  () => resource.data.value,
  (value) => {
    if (!value) return
    savedCase.value = value.consultation
    const facts = Object.fromEntries(
      (value.consultation?.facts || []).map((fact) => [fact.key, fact]),
    )
    function choice(key) {
      return facts[key]?.state === 'UNKNOWN' ? 'UNKNOWN' : facts[key]?.value || ''
    }
    Object.assign(form, {
      moveOutDate: facts.MOVE_OUT_DATE?.value || value.lease.currentTerms.endDate,
      seniorRights: choice('SENIOR_RIGHTS'),
      depositInsurance: choice('DEPOSIT_INSURANCE'),
    })
    initial.value = JSON.stringify(form)
  },
  { immediate: true },
)
watch(form, () => (saved.value = false))
async function start() {
  if (starting.value) return
  starting.value = true
  startError.value = null
  try {
    const body = {
      moveOutDate: form.moveOutDate,
      seniorRights: form.seniorRights || null,
      depositInsurance: form.depositInsurance || null,
    }
    if (editing.value && savedCase.value) {
      savedCase.value = await saveConsultationFacts(savedCase.value.caseId, {
        ...body,
        revision: savedCase.value.revision,
      })
      initial.value = JSON.stringify(form)
      saved.value = true
    } else {
      const created = await startConsultation(lease.value.leaseId, body)
      initial.value = JSON.stringify(form)
      await router.replace({ name: 'consultation-case', params: { caseId: created.caseId } })
    }
  } catch (failure) {
    startError.value = failure
  } finally {
    starting.value = false
  }
}
</script>
<template>
  <section class="page page-form">
    <p class="breadcrumb">
      <RouterLink
        :to="
          editing
            ? { name: 'profile' }
            : { name: 'lease-detail', params: { leaseId: route.params.leaseId } }
        "
        >이전</RouterLink
      >
    </p>
    <h1>{{ editing ? '저장한 상담 정보' : '저장한 계약으로 상담을 시작해요' }}</h1>
    <p class="muted page-intro">
      {{
        editing
          ? '계약별로 입력한 정보를 확인하고 수정해요.'
          : '주소와 보증금은 다시 입력할 필요가 없어요.'
      }}
    </p>
    <ResourceState
      :has-content="Boolean(resource.data.value)"
      skeleton="consultation-start"
      :loading="resource.loading.value"
      :error="resource.error.value"
      back="/refunds"
      @retry="resource.reload"
    />
    <QuestionFlow
      :key="route.fullPath"
      :busy="starting"
      :questions="[
        '언제 이사 나가시나요?',
        '선순위 권리가 있나요?',
        '보증금 반환보증에 가입했나요?',
      ]"
      v-skeleton="resource.loading.value"
      v-if="resource.data.value && !resource.error.value"
      class="stack"
      @finish="start"
    >
      <template #context="{ index }"
        ><div v-if="!index && !editing && savedCase" class="notice stack">
          <RouterLink
            class="button button-primary"
            :to="{ name: 'consultation-case', params: { caseId: savedCase.caseId } }"
            >최근 상담 이어보기 →</RouterLink
          >
          <p>
            새 상담을 시작하려면 아래 내용을 확인해 주세요. 이전 상담의 퇴거일과 권리·보증 답변이
            있으면 미리 채웠어요.
          </p>
        </div>
        <p v-if="resource.data.value.historyUnavailable" role="status">
          이전 상담을 불러오지 못했어요.
          <button
            type="button"
            class="button button-secondary"
            v-if="!dirty"
            @click="resource.reload"
          >
            다시 조회
          </button>
        </p>
        <details>
          <summary>계약 정보 확인 · 미반환 {{ won(lease.remaining) }}</summary>
          <dl class="detail-rows">
            <div>
              <dt>선택한 계약</dt>
              <dd>{{ homeName(lease.homeCard) }}</dd>
            </div>
            <div>
              <dt>미반환 보증금</dt>
              <dd>{{ won(lease.remaining) }}</dd>
            </div>
            <div>
              <dt>전입신고</dt>
              <dd>
                <RouterLink
                  :to="{
                    name: 'lease-checks-edit',
                    params: { leaseId: lease.leaseId },
                    query: { from: route.name, caseId: savedCase?.caseId },
                  }"
                  >{{ displayDate(checks.MOVE_IN_REPORT) }}</RouterLink
                >
              </dd>
            </div>
            <div>
              <dt>확정일자</dt>
              <dd>
                <RouterLink
                  :to="{
                    name: 'lease-checks-edit',
                    params: { leaseId: lease.leaseId },
                    query: { from: route.name, caseId: savedCase?.caseId },
                  }"
                  >{{ displayDate(checks.FIXED_DATE) }}</RouterLink
                >
              </dd>
            </div>
          </dl>
        </details>
        <section v-if="editing && savedCase" class="stack" aria-labelledby="saved-facts-title">
          <h2 id="saved-facts-title">상담에서 확인한 정보</h2>
          <dl class="detail-rows">
            <div
              v-for="fact in savedCase.facts.filter((item) =>
                ['BUILDING_STATUS', 'SENIOR_MORTGAGE_DATE'].includes(item.key),
              )"
              :key="fact.key"
            >
              <dt>{{ fact.label }}</dt>
              <dd>{{ factValue(fact) }}</dd>
            </div>
          </dl>
          <p class="muted">추가 확인이 필요한 정보는 상담 질문에서 이어서 입력할 수 있어요.</p>
        </section>
        <p v-if="editing && !savedCase" class="notice">
          아직 저장한 상담 정보가 없어요. 아래 내용을 확인하고 첫 상담을 시작하세요.
        </p> </template
      ><template #default="{ index }"
        ><FormField
          v-if="index === 0"
          v-model="form.moveOutDate"
          label="퇴거일 (예정일 포함)"
          help="저장된 퇴거일이 없으면 계약 종료일을 표시해요. 실제 날짜와 다르면 수정해 주세요."
          type="date"
          required
          :disabled="starting"
          :error="fieldError(startError, 'moveOutDate')"
        />
        <label v-else-if="index === 1" class="select-field"
          >등기 권리<select v-model="form.seniorRights" :disabled="starting">
            <option value="">나중에 답할게요</option>
            <option value="NONE">없어요</option>
            <option value="EXISTS">있어요</option>
            <option value="UNKNOWN">모름</option>
          </select></label
        >
        <label v-else class="select-field"
          >보증 가입<select v-model="form.depositInsurance" :disabled="starting">
            <option value="">나중에 답할게요</option>
            <option value="JOINED">가입했어요</option>
            <option value="NOT_JOINED">가입하지 않았어요</option>
            <option value="UNKNOWN">모름</option>
          </select></label
        >
        <p v-if="index" class="muted">모르는 항목은 ‘모름’으로 선택해도 괜찮아요.</p>
        <p v-if="saved" role="status" class="notice">
          상담 정보를 저장했어요. 바뀐 정보는 다시 확인한 후 분석해 주세요. 지난 결과는 수정 전
          기준이에요.
        </p>
        <p v-if="startError" class="status-error" role="alert">{{ startError.message }}</p>
        <button
          v-if="startError?.status === 409"
          type="button"
          class="button button-secondary"
          @click="resource.reload"
        >
          최신 상담 정보 불러오기
        </button>

        <p v-if="savedCase?.status === 'ANALYZING'" class="muted">
          분석 중에는 정보를 수정할 수 없어요. 분석이 끝난 뒤 다시 불러오세요.
        </p>
        <RouterLink
          v-if="editing && savedCase"
          class="text-action"
          :to="{ name: 'consultation-case', params: { caseId: savedCase.caseId } }"
          >{{ saved ? '수정한 정보로 상담 이어가기' : '이 상담 열기' }} →</RouterLink
        > </template
      ><template #finish
        ><button
          class="button button-primary"
          type="submit"
          :disabled="
            starting || savedCase?.status === 'ANALYZING' || (editing && savedCase && !dirty)
          "
        >
          {{
            starting
              ? '처리 중…'
              : editing && savedCase
                ? '저장'
                : savedCase
                  ? '새 상담 시작'
                  : '상담 시작'
          }}
        </button>
      </template></QuestionFlow
    >
    <UnsavedChangesDialog :dirty="dirty" :pending="starting" />
  </section>
</template>
