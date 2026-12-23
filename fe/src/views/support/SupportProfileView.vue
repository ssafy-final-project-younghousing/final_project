<script setup>
import SupportHomeContext from '../../components/housing/SupportHomeContext.vue'
import { ref, onMounted, onScopeDispose } from 'vue'
import { useRouter } from 'vue-router'
import { useHousingStore } from '../../stores/housing.js'
import { useAuthStore } from '../../stores/auth.js'
import { getProfile, saveProfile, medianIncome } from '../../api/support.js'
import SupportConditionsForm from '../../components/housing/SupportConditionsForm.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import JourneyStepper from '../../components/housing/JourneyStepper.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import ResourceState from '../../components/common/ResourceState.vue'
import { won } from '../../utils/housing.js'
const store = useHousingStore(),
  auth = useAuthStore(),
  router = useRouter(),
  error = ref(null),
  busy = ref(false),
  income = ref(null),
  incomeError = ref(null),
  canSubmit = ref(false),
  subStep = ref(1),
  profileLoading = ref(Boolean(auth.user && !store.supportHome?.loaded)),
  incomeLoading = ref(false)
const profileController = new AbortController()
let incomeController
onScopeDispose(() => {
  profileController.abort()
  incomeController?.abort()
})
onMounted(async () => {
  if (auth.user && !store.supportHome?.loaded) {
    try {
      const profile = await getProfile(profileController.signal)
      if (profileController.signal.aborted) return
      if (profile.exists) {
        Object.keys(store.supportProfile).forEach((key) => {
          if (
            store.supportHome &&
            ['regionSido', 'regionSigungu', 'bjdCode', 'preferredRegions'].includes(key)
          )
            return
          if (Object.hasOwn(profile, key)) store.supportProfile[key] = profile[key]
        })
      }
      if (store.supportHome) store.supportHome.loaded = true
    } catch (e) {
      if (!profileController.signal.aborted) error.value = e
    } finally {
      if (!profileController.signal.aborted) profileLoading.value = false
    }
  }
})
async function next() {
  if (busy.value || profileLoading.value) return
  busy.value = true
  error.value = null
  try {
    if (auth.user && !store.supportHome) await saveProfile(store.supportProfile)
    if (profileController.signal.aborted) return
    if (store.supportHome) store.supportHome.regionOnly = false
    await router.push({ name: 'policies', query: store.supportHome ? {} : { analyze: '1' } })
  } catch (e) {
    error.value = e
  } finally {
    busy.value = false
  }
}
async function showIncome() {
  incomeController?.abort()
  incomeController = new AbortController()
  const signal = incomeController.signal
  incomeError.value = null
  incomeLoading.value = true
  try {
    const response = await medianIncome(signal)
    if (!signal.aborted) income.value = response
  } catch (e) {
    if (!signal.aborted) incomeError.value = e
  } finally {
    if (!signal.aborted) incomeLoading.value = false
  }
}
</script>
<template>
  <section class="page page-form housing-page">
    <JourneyStepper v-if="!store.supportHome"
      :steps="['조건 입력', '지원 탐색', '원문 확인', '신청 준비']"
      :current="1"
      :reachable="1"
      :sub-steps="5"
      :sub-current="subStep"
    />
    <SupportHomeContext>
      <PageHeading :title="store.supportHome ? '내 조건 추가' : '맞춤 주거 지원 찾기'" />
    </SupportHomeContext>
    <ResourceState skeleton="form" :has-content="true" :loading="profileLoading" />
    <form v-skeleton="profileLoading" @submit.prevent="next">
      <SupportConditionsForm
        :key="store.supportHome ? 'regional' : 'personal'"
        :values="store.supportProfile"
        :skip-region="Boolean(store.supportHome)"
        conversational
        @complete="next"
        @ready-change="canSubmit = $event"
        @step-change="subStep = $event"
        ><button
          type="button"
          class="button button-outline"
          :disabled="incomeLoading"
          @click="showIncome"
        >
          소득 구간 기준 안내
        </button></SupportConditionsForm
      ><ResourceState :error="error" @retry="next" />
      <p v-if="!auth.user && canSubmit" class="muted housing-caption support-guest-note">
        로그인하지 않아도 조건을 비교할 수 있어요. 현재 입력은 이 화면 흐름에서만 유지됩니다.
      </p>
      <div v-if="canSubmit" class="housing-actions">
        <button class="button button-primary" :disabled="busy">
          {{ auth.user && !store.supportHome ? '저장하고 지원 보기' : '맞춤 지원 보기' }}
        </button>
      </div>
    </form>
    <ResourceState
      skeleton="table"
      :loading="incomeLoading"
      :error="incomeError"
      @retry="showIncome"
    />
    <section v-if="income && !incomeLoading" class="panel housing-section stack">
      <h2>{{ income.baseYear }}년 소득 기준</h2>
      <p class="muted">{{ income.sourceNotice }}</p>
      <a
        href="https://www.mohw.go.kr/menu.es?mid=a10708010900"
        target="_blank"
        rel="noopener noreferrer"
        >보건복지부 원문 확인 ↗</a
      >
      <div class="housing-table-wrap">
        <table>
          <thead>
            <tr>
              <th>가구원</th>
              <th>50%</th>
              <th>100%</th>
              <th>150%</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="row in income.items" :key="row.householdSize">
              <td>{{ row.householdSize }}인</td>
              <td>{{ won(row.pct50Won) }}</td>
              <td>{{ won(row.pct100Won) }}</td>
              <td>{{ won(row.pct150Won) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </section>
</template>
