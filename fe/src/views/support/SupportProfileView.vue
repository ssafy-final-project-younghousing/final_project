<script setup>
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
  profileLoading = ref(Boolean(auth.user)),
  incomeLoading = ref(false)
const profileController = new AbortController()
let incomeController
onScopeDispose(() => { profileController.abort(); incomeController?.abort() })
onMounted(async () => {
  if (auth.user) {
    try {
      const profile = await getProfile(profileController.signal)
      if (profileController.signal.aborted) return
      if (profile.exists) {
        Object.keys(store.profile).forEach((key) => {
          if (Object.hasOwn(profile, key)) store.profile[key] = profile[key]
        })
      }
    } catch (e) {
      if (!profileController.signal.aborted) error.value = e
    } finally {
      if (!profileController.signal.aborted) profileLoading.value = false
    }
  }
})
async function next() {
  busy.value = true
  error.value = null
  try {
    if (auth.user) await saveProfile(store.profile)
    await router.push({ name: 'policies', query: { analyze: '1' } })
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
    <JourneyStepper
      :steps="['조건 입력', '지원 탐색', '원문 확인', '신청 준비']"
      :current="1"
      :reachable="1"
      :sub-steps="5"
      :sub-current="subStep"
    />
    <PageHeading
      title="나에게 맞는 지원을 찾아볼까요?"
      description="필요한 정보만 선택해 주세요. 모르는 항목은 확인 필요로 남길 수 있어요."
    >
      <template #action>
        <RouterLink :to="{ name: 'policies', query: { all: '1' } }"
          >조건 없이 전체 지원 보기 →</RouterLink
        >
      </template>
    </PageHeading>
    <ResourceState skeleton="form" :has-content="true" :loading="profileLoading" /><form v-skeleton="profileLoading" @submit.prevent="next">
      <SupportConditionsForm
        :values="store.profile"
        conversational
        @complete="next"
        @ready-change="canSubmit = $event"
        @step-change="subStep = $event"
        ><button type="button" class="button button-outline" :disabled="incomeLoading" @click="showIncome">
          소득 구간 기준 안내
        </button></SupportConditionsForm
      ><ResourceState :error="error" @retry="next" />
      <p v-if="!auth.user && canSubmit" class="muted housing-caption support-guest-note">
        로그인하지 않아도 조건을 비교할 수 있어요. 현재 입력은 이 화면 흐름에서만 유지됩니다.
      </p>
      <div v-if="canSubmit" class="housing-actions">
        <button class="button button-primary" :disabled="busy">
          {{ auth.user ? '저장하고 지원 보기' : '맞춤 지원 바로 보기' }}
        </button>
      </div>
    </form>
    <ResourceState skeleton="table" :loading="incomeLoading" :error="incomeError" @retry="showIncome" />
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
