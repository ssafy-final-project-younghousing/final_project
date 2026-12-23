<script setup>
import RegionalSupportLink from '../../components/housing/RegionalSupportLink.vue'
import LoadingSkeleton from '../../components/common/LoadingSkeleton.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, reactive, ref, watch, onScopeDispose } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { useHousingStore } from '../../stores/housing.js'
import { useAuthStore } from '../../stores/auth.js'
import {
  getHome,
  previewExpense,
  simulateExpense,
  saveExpense,
  getRates,
  expenseHistory,
} from '../../api/housing.js'
import { createRequestKeys } from '../../api/requestKeys.js'
import { useResource } from '../../composables/useResource.js'
import ExpenseFields from '../../components/housing/ExpenseFields.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import { expenseInput, expenseDraftForHome, won } from '../../utils/housing.js'
const route = useRoute(),
  router = useRouter(),
  store = useHousingStore(),
  auth = useAuthStore()
const simulator = computed(() => route.name === 'expense-simulator')
const historyMode = computed(() => route.name === 'expense-history')
const id = computed(() => route.params.homeCardId || route.query.homeCardId)
const homeCard = ref(null)
onBeforeRouteLeave((to) => {
  if (['support-profile', 'policies'].includes(to.name) && homeCard.value && contextReady.value) {
    store.setExpenseDraft(id.value, expenseInput(values))
    store.exploreSupport(
      { ...homeCard.value, monthlyRentManwon: values.monthlyRentManwon },
      route.fullPath,
    )
  }
})
const values = reactive({ ...store.expense })
const baseline = ref(expenseInput({ ...store.expense }))
const result = ref(null),
  error = ref(null),
  busy = ref(false),
  saved = ref(false),
  rateInfo = ref(null),
  ratesError = ref(null),
  ratesOpen = ref(false),
  ratesLoading = ref(false)
const keyFor = createRequestKeys()
const contextReady = ref(false),
  contextLoading = ref(false),
  contextError = ref(null)
let contextController
let controller, timer, ratesController
const history = useResource(
  (value, signal) => (value ? expenseHistory(value, signal) : Promise.resolve(null)),
  () => (historyMode.value ? id.value : null),
)
async function calculate() {
  controller?.abort()
  controller = new AbortController()
  const signal = controller.signal
  busy.value = true
  error.value = null
  saved.value = false
  try {
    const input = expenseInput(values)
    result.value = simulator.value
      ? await simulateExpense(
          { baseline: baseline.value, scenarios: [{ scenarioKey: 'changed', input }] },
          signal,
        )
      : await previewExpense(input, signal)
  } catch (e) {
    if (!signal.aborted) {
      error.value = e
      result.value = null
    }
  } finally {
    if (!signal.aborted) busy.value = false
  }
}
async function loadContext() {
  contextController?.abort()
  controller?.abort()
  clearTimeout(timer)
  result.value = null
  homeCard.value = null
  contextReady.value = false
  contextError.value = null
  if (!id.value || historyMode.value) {
    contextReady.value = true
    contextLoading.value = false
    return
  }
  contextLoading.value = true
  contextController = new AbortController()
  const signal = contextController.signal
  try {
    const detail = await getHome(id.value, signal)
    if (signal.aborted) return
    homeCard.value = detail.card
    const draft =
      store.expenseHomeId === String(id.value)
        ? expenseInput(store.expense)
        : expenseDraftForHome(detail)
    Object.assign(values, draft)
    baseline.value = expenseInput(draft)
    store.setExpenseDraft(id.value, draft)
    contextReady.value = true
  } catch (failure) {
    if (!signal.aborted) contextError.value = failure
  } finally {
    if (!signal.aborted) contextLoading.value = false
  }
}
watch([id, historyMode], loadContext, { immediate: true })
watch(simulator, () => {
  Object.assign(values, store.expense)
  baseline.value = expenseInput(store.expense)
})
watch(
  [values, simulator, contextReady],
  () => {
    clearTimeout(timer)
    if (!historyMode.value && contextReady.value) timer = setTimeout(calculate, 350)
  },
  { deep: true, immediate: true },
)
onScopeDispose(() => {
  ratesController?.abort()
  clearTimeout(timer)
  controller?.abort()
  contextController?.abort()
})
const current = computed(() => (simulator.value ? result.value?.scenarios?.[0] : result.value))
const total = computed(() => current.value?.totalMonthlyBurdenWon ?? 0)
const oldTotal = computed(() => result.value?.baseline?.totalMonthlyBurdenWon ?? total.value)
const scale = computed(() => Math.max(800000, total.value, oldTotal.value))
const delta = computed(() => total.value - oldTotal.value)
async function save() {
  busy.value = true
  error.value = null
  try {
    const json = expenseInput(values)
    await saveExpense(id.value, json, keyFor({ id: id.value, ...json }))
    store.setExpenseDraft(id.value, json)
    saved.value = true
  } catch (e) {
    error.value = e
  } finally {
    busy.value = false
  }
}
function apply() {
  store.setExpenseDraft(id.value, expenseInput(values))
  router.push(
    id.value
      ? { name: 'expenses', params: { homeCardId: id.value } }
      : { name: 'expense-calculator' },
  )
}
async function rates() {
  ratesController?.abort()
  ratesController = new AbortController()
  const signal = ratesController.signal
  ratesOpen.value = true
  ratesError.value = null
  ratesLoading.value = true
  try {
    const response = await getRates(signal)
    if (!signal.aborted) rateInfo.value = response
  } catch (e) {
    if (!signal.aborted) ratesError.value = e
  } finally {
    if (!signal.aborted) ratesLoading.value = false
  }
}
function chooseRate(rate) {
  values.loanAnnualRatePct = rate.avgAnnualRatePct
  ratesOpen.value = false
}
function reset() {
  Object.assign(values, baseline.value)
}
</script>
<template>
  <section class="page page-wide housing-page">
    <PageHeading
      :title="
        historyMode
          ? '저장한 월 부담 계산'
          : simulator
            ? '월 부담을 바꿔보세요'
            : '한 달, 얼마가 필요할까요?'
      "
      :description="
        historyMode
          ? '저장 당시의 조건과 결과를 함께 확인하세요.'
          : '월세·관리비와 대출 납입액을 나누어 계산해요. 지원금은 자동 차감하지 않아요.'
      "
      :back="id ? { name: 'home-detail', params: { homeCardId: id } } : { name: 'homes' }"
    />
    <ResourceState
      skeleton="form"
      :has-content="true"
      :loading="contextLoading"
      :error="contextError"
      @retry="loadContext"
    />
    <template v-if="historyMode"
      ><ResourceState
        :has-content="Boolean(history.data.value?.items.length)"
        skeleton="records"
        :loading="history.loading.value"
        :error="history.error.value"
        @retry="history.reload"
      />
      <div v-skeleton="history.loading.value" v-if="history.data.value?.items.length" class="stack">
        <article
          v-for="(item, index) in history.data.value.items"
          :key="item.expenseAnalysisId || index"
          class="panel"
        >
          <div class="section-heading">
            <h2>{{ won(item.totalMonthlyBurdenWon) }}</h2>
            <span class="muted">{{ new Date(item.createdAt).toLocaleDateString('ko-KR') }}</span>
          </div>
          <p>
            월세 {{ won(item.monthlyRentManwon * 10000) }} · 관리비
            {{ won(item.maintenanceFeeManwon * 10000) }} · 대출
            {{ won(item.calculatedLoanPaymentWon) }}
          </p>
          <p class="muted">{{ item.loanAnnualRatePct }}% · {{ item.loanRepaymentType }}</p>
        </article>
      </div>
      <p v-else-if="!history.loading.value && !history.error.value" class="notice">
        아직 저장한 계산이 없어요.
      </p>
      <div class="housing-actions">
        <RouterLink
          class="button button-primary"
          :to="{ name: 'expenses', params: { homeCardId: id } }"
          >월 부담 계산하기</RouterLink
        >
      </div></template
    >
    <template v-else-if="!contextError"
      ><form v-skeleton="contextLoading" class="housing-two-columns" @submit.prevent="calculate">
        <div class="stack">
          <h2>대출과 지출 조건</h2>
          <ExpenseFields :values="values" />
          <div class="housing-inline-actions">
            <button
              type="button"
              class="button"
              :class="values.loanAnnualRatePct === 3 ? 'button-primary' : 'button-secondary'"
              @click="values.loanAnnualRatePct = 3"
            >
              3.0%</button
            ><button
              type="button"
              class="button"
              :class="values.loanAnnualRatePct === 4 ? 'button-primary' : 'button-secondary'"
              @click="values.loanAnnualRatePct = 4"
            >
              4.0%</button
            ><button type="button" class="button button-secondary" @click="rates">참고 금리</button>
          </div>
          <p class="muted housing-caption">
            금리는 직접 입력할 수 있어요. 초기 입력값은 계산 예시이며 실제 대출 조건이 아닙니다.
          </p>
        </div>
        <aside class="housing-burden-result stack" aria-live="polite" :aria-busy="busy">
          <p>예상 월 부담</p>
          <LoadingSkeleton
            v-if="busy && !current"
            layout="stats"
            :count="1"
            label="월 부담을 계산하고 있어요."
          /><strong v-else v-skeleton="busy" class="housing-number">{{
            current ? won(total) : busy ? '계산 중…' : '조건을 확인해 주세요'
          }}</strong>
          <p>
            {{
              simulator && current
                ? delta === 0
                  ? '현재와 월 부담이 같아요.'
                  : '월 ' + won(Math.abs(delta)) + (delta > 0 ? ' 늘어나요.' : ' 줄어들어요.')
                : '입력 조건을 바꾸면 결과가 갱신돼요.'
            }}
          </p>
          <div class="skeleton-inline" v-skeleton="busy" v-if="current">
            <div v-if="simulator" class="housing-gauge">
              <div>
                <span>현재 · 연 {{ baseline.loanAnnualRatePct }}%</span
                ><strong>{{ won(oldTotal) }}</strong>
              </div>
              <div class="gauge-track">
                <span class="baseline" :style="{ width: (oldTotal / scale) * 100 + '%' }"></span>
              </div>
            </div>
            <div class="housing-gauge">
              <div>
                <span
                  >{{ simulator ? '변경' : '입력 조건' }} · 연 {{ values.loanAnnualRatePct }}%</span
                ><strong>{{ won(total) }}</strong>
              </div>
              <div class="gauge-track">
                <span :style="{ width: (total / scale) * 100 + '%' }"></span>
              </div>
            </div>
            <div class="range-labels">
              <small>0원</small><small>{{ won(scale) }}</small>
            </div>
            <hr />
            <dl class="detail-rows">
              <div>
                <dt>월세</dt>
                <dd>{{ won(Number(values.monthlyRentManwon) * 10000) }}</dd>
              </div>
              <div>
                <dt>관리비</dt>
                <dd>{{ won(Number(values.maintenanceFeeManwon) * 10000) }}</dd>
              </div>
              <div>
                <dt>대출 납입액</dt>
                <dd>{{ won(current.calculatedLoanPaymentWon) }}</dd>
              </div>
            </dl>
            <p class="housing-caption muted">
              {{
                values.loanRepaymentType === 'INTEREST_ONLY'
                  ? '대출금 × 연 금리 ÷ 12개월'
                  : values.loanRepaymentType === 'EQUAL_P_I'
                    ? '대출금·월 금리·기간에 따른 원리금 균등상환식'
                    : '직접 입력한 월 납입액'
              }}
              · 원 단위 반올림
            </p>
          </div>
          <ResourceState :error="error" @retry="calculate" /><button
            class="button button-outline"
            :disabled="busy"
          >
            다시 계산
          </button>
        </aside>
      </form>
      <p v-if="saved" class="notice" role="status">이 집의 월 부담 계산을 저장했어요.</p>
      <div class="housing-actions">
        <button v-if="simulator" type="button" class="button button-secondary" @click="reset">
          초기화</button
        ><RouterLink
          v-else
          class="button button-secondary"
          :to="{ name: 'expense-simulator', query: id ? { homeCardId: id } : {} }"
          @click="store.setExpenseDraft(id.value, expenseInput(values))"
          >조건 바꿔보기</RouterLink
        ><button
          v-if="simulator"
          class="button button-primary"
          :disabled="busy || !current"
          @click="apply"
        >
          계산에 적용</button
        ><button
          v-else-if="id && auth.user"
          class="button button-primary"
          :disabled="busy || !current"
          @click="save"
        >
          계산 저장</button
        ><RegionalSupportLink v-if="!simulator" :address="homeCard?.addressText" />
      </div>
      <section v-if="ratesOpen" class="panel stack housing-section">
        <div class="section-heading">
          <h2>참고 금리</h2>
          <button type="button" class="housing-text-action" @click="ratesOpen = false">닫기</button>
        </div>
        <ResourceState
          skeleton="records"
          :count="3"
          :loading="ratesLoading"
          :has-content="Boolean(rateInfo)"
          :error="ratesError"
          @retry="rates"
        />
        <div class="skeleton-inline" v-skeleton="ratesLoading" v-if="rateInfo">
          <p class="muted">
            {{ rateInfo.disclaimer || '확인된 참고 금리 자료가 없어요. 직접 금리를 입력하세요.' }}
          </p>
          <button
            v-for="rate in rateInfo.items"
            :key="rate.bankName + ':' + rate.hfHouseTypeCode"
            class="button button-outline"
            @click="chooseRate(rate)"
          >
            {{ rate.bankName }} · 평균 연 {{ rate.avgAnnualRatePct }}%
            <span class="housing-caption"
              >{{ rate.minAnnualRatePct }}~{{ rate.maxAnnualRatePct }}% ·
              {{ rate.sampleCount }}건</span
            >
          </button>
        </div>
      </section>
    </template>
  </section>
</template>
