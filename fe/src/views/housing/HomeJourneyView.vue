<script setup>
import QuestionFlow from '../../components/common/QuestionFlow.vue'
import LoadingSkeleton from '../../components/common/LoadingSkeleton.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, nextTick, reactive, ref, watch } from 'vue'
import { useRouter, useRoute, onBeforeRouteLeave } from 'vue-router'
import { useHousingStore } from '../../stores/housing.js'
import { useAuthStore } from '../../stores/auth.js'
import {
  createHome,
  getHome,
  updateHome,
  searchAddresses,
  getTransactions,
} from '../../api/housing.js'
import { createRequestKeys } from '../../api/requestKeys.js'
import FormField from '../../components/common/FormField.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import SelectField from '../../components/housing/SelectField.vue'
import JourneyStepper from '../../components/housing/JourneyStepper.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import { propertyOptions, leaseOptions } from '../../utils/housing.js'
import { useResource } from '../../composables/useResource.js'
import LocationMap from '../../components/housing/LocationMap.vue'
const router = useRouter(),
  route = useRoute(),
  auth = useAuthStore(),
  store = useHousingStore()
const selectedDong = ref(null),
  selectedHex = ref(null),
  transactionPage = ref(0)
const defaultMapCoordinates = {
  addressText: '대전 중구 태평동',
  latitude: 36.3256,
  longitude: 127.3924,
  precision: 'DONG_CENTER',
}
const budgetOptions = [
  { label: '예산 전체', value: null },
  { label: '40만 이하', value: 40 },
  { label: '50만 이하', value: 50 },
  { label: '60만 이하', value: 60 },
  { label: '80만 이하', value: 80 },
]
const maxMonthlyBudget = ref(null)
const budgetOnly = ref(false)
const displayedHighlights = computed(() => {
  const list = explorerMap.value?.highlights || []
  if (!budgetOnly.value || !maxMonthlyBudget.value || form.leaseType === 'JEONSE') return list
  return list.filter((place) => explorerMap.value.placeBudgetState(place) !== 'over')
})
function selectHex(hex) {
  selectedHex.value = hex
  building.value = null
  const topDong = hex.dongs?.[0]
  if (topDong) {
    selectedDong.value = { bjdCode: topDong.bjdCode, umdName: topDong.umdName }
    transactionPage.value = 0
  }
}
const nearby = useResource(
  (key, signal) =>
    selectedDong.value
      ? getTransactions(
          selectedDong.value.bjdCode,
          {
            propertyType: store.home.propertyType,
            leaseType: store.home.leaseType,
            months: 12,
            page: transactionPage.value,
            size: 5,
          },
          signal,
        )
      : Promise.resolve(null),
  () => [
    selectedDong.value?.bjdCode,
    store.home.propertyType,
    store.home.leaseType,
    transactionPage.value,
  ],
)
function selectDong(dong) {
  selectedDong.value = dong
  transactionPage.value = 0
}
const form = route.params.homeCardId ? reactive({ ...store.home }) : store.home
const heading = ref(null)
const pendingPlace = ref(null)
const explorerMap = ref(null)
const mapAddress = ref(form.addressText)
const mapCategory = ref(form.propertyType === 'OFFICETEL' ? 'OFFICETEL' : 'APT')
const building = ref(null)
const latest = computed(() => building.value?.trades?.find((t) => t.leaseType === form.leaseType))
function useLatest() {
  if (!latest.value || !canAdvance.value) return
  applyTrade(latest.value)
  next()
}
const chosen = ref(form.addressText)
const tradeNote = ref('')
function manualAddress() {
  pendingPlace.value = null
  building.value = null
  mapAddress.value = ''
  chosen.value = search.value = ''
  form.areaM2 = form.depositManwon = form.monthlyRentManwon = form.maintenanceFeeManwon = ''
  form.bun = null
  form.ji = null
  form.platGbCd = '0'
  form.cardLabel = ''
  form.propertyType = null
  tradeNote.value = ''
}
watch(
  () => [form.propertyType, form.leaseType],
  () => {
    if (tradeNote.value)
      tradeNote.value = '조건이 변경됐어요. 이전 거래에서 가져온 면적과 금액을 다시 확인해 주세요.'
  },
)
function applyTrade(item, event) {
  if (event) event.currentTarget.closest('details').open = false
  form.areaM2 = item.areaM2
  form.depositManwon = item.depositManwon
  form.monthlyRentManwon = item.monthlyRentManwon ?? ''
  tradeNote.value =
    item.dealDate + ' 신고 거래를 적용했어요. 실제 매물 조건과 관리비를 확인해 주세요.'
}

const step = ref(1),
  reached = ref(1),
  search = ref(form.addressText),
  results = ref([]),
  busy = ref(false),
  error = ref(null),
  searchError = ref(null),
  editLoading = ref(false)
const samples = useResource(
  (key, signal) =>
    key[0] && key[1] && key[2]
      ? getTransactions(
          key[1],
          { propertyType: key[2], leaseType: key[3], months: 1, page: 0, size: 10 },
          signal,
        )
      : null,
  () => [step.value === 2, form.bjdCode, form.propertyType, form.leaseType],
)
const editing = computed(() => Boolean(route.params.homeCardId))
const keyFor = createRequestKeys()
const canAdvance = computed(
  () =>
    !searching.value &&
    !pendingPlace.value &&
    search.value === chosen.value &&
    form.addressText.trim() &&
    /^\d{10}$/.test(form.bjdCode) &&
    form.umdName.trim(),
)
const searching = ref(false)
const searched = ref(false)
watch(step, async () => {
  await nextTick()
  heading.value?.focus({ preventScroll: true })
  window.scrollTo({
    top: 0,
    behavior: window.matchMedia('(prefers-reduced-motion: reduce)').matches ? 'instant' : 'smooth',
  })
})
watch(search, () => {
  pendingPlace.value = null
  if (search.value !== chosen.value) reached.value = 1
  searchController?.abort()
  results.value = []
  searched.value = searching.value = false
  searchError.value = null
})
let searchController
async function findAddress(place = null) {
  pendingPlace.value = place
  reached.value = 1
  searchController?.abort()
  if (!search.value.trim()) return
  searching.value = true
  results.value = []
  searchController = new AbortController()
  const signal = searchController.signal
  searchError.value = null
  try {
    let keyword = search.value.trim()
    const region = !place && keyword.match(/^(.+[동읍면리구시군])\s+(아파트|오피스텔)$/)
    if (region) {
      keyword = region[1]
      mapCategory.value = region[2] === '아파트' ? 'APT' : 'OFFICETEL'
    }
    const response = await searchAddresses(
      place?.address?.trim() || (place ? [form.umdName, place.name].join(' ').trim() : keyword),
      signal,
    )
    if (signal.aborted) return
    if (
      !place &&
      response.items.length === 1 &&
      !response.hasMore &&
      response.items[0].addressText
    ) {
      choose(response.items[0])
      return
    }
    results.value = response.items
    searched.value = true
    if (
      place &&
      response.items.length === 1 &&
      !response.hasMore &&
      response.items[0].bun &&
      (place.address === response.items[0].addressText ||
        place.address === response.items[0].roadAddressText)
    )
      choose(response.items[0])
    else if (place) {
      await nextTick()
      document.querySelector('.address-search-row')?.scrollIntoView({ block: 'center' })
    }
  } catch (e) {
    if (!signal.aborted) searchError.value = e
  } finally {
    if (!signal.aborted) searching.value = false
  }
}
async function selectPlace(place) {
  search.value = place.name
  await nextTick()
  await findAddress(place)
  if (canAdvance.value && !pendingPlace.value && !results.value.length)
    await nextTick(() =>
      document.querySelector('.housing-layout .panel')?.scrollIntoView({ block: 'nearest' }),
    )
}
function choose(item) {
  const place =
    pendingPlace.value &&
    (item.buildingName === pendingPlace.value.name ||
      (pendingPlace.value.address &&
        [item.addressText, item.roadAddressText].includes(pendingPlace.value.address)))
      ? pendingPlace.value
      : null
  building.value = place
  if (!place || !mapAddress.value) mapAddress.value = item.addressText
  const name = place?.name || item.buildingName || item.addressText
  if (item.addressText !== form.addressText) {
    Object.assign(form, {
      areaM2: '',
      depositManwon: '',
      monthlyRentManwon: '',
      maintenanceFeeManwon: '',
    })
    tradeNote.value = ''
  }
  Object.assign(form, item, {
    cardLabel: name,
    bun: item.bun || null,
    ji: item.ji || null,
    propertyType:
      place?.propertyType ||
      (/오피스텔/.test(name) ? 'OFFICETEL' : /아파트/.test(name) ? 'APARTMENT' : null),
  })
  if (!place) {
    if (form.propertyType === 'OFFICETEL') mapCategory.value = 'OFFICETEL'
    if (form.propertyType === 'APARTMENT') mapCategory.value = 'APT'
  }
  pendingPlace.value = null
  selectedDong.value = null
  selectedHex.value = null
  chosen.value = item.addressText
  results.value = []
  searched.value = false
  search.value = item.addressText
}
function next() {
  if (canAdvance.value) {
    mapAddress.value = form.addressText
    form.sggCode = form.bjdCode.slice(0, 5)
    form.bjdongCode = form.bjdCode.slice(5)
    step.value = 2
    reached.value = 2
  }
}
async function submit() {
  if (busy.value) return
  busy.value = true
  error.value = null
  try {
    const json = {
      ...form,
      areaM2: Number(form.areaM2),
      depositManwon: Number(form.depositManwon),
      monthlyRentManwon: form.leaseType === 'JEONSE' ? 0 : Number(form.monthlyRentManwon),
      maintenanceFeeManwon: Number(form.maintenanceFeeManwon),
    }
    const result = editing.value
      ? await updateHome(route.params.homeCardId, json)
      : await createHome(json, keyFor(json))

    const created = !editing.value
    const failure = await router.push({
      name: 'home-detail',
      params: { homeCardId: result.card.homeCardId },
    })
    if (created && !failure) store.resetHome()
  } catch (e) {
    error.value = e
  } finally {
    busy.value = false
  }
}
watch(
  () => route.params.homeCardId,
  async (id) => {
    if (id) {
      editLoading.value = true
      busy.value = true
      try {
        Object.assign(form, (await getHome(id)).card)
        search.value = chosen.value = form.addressText
        step.value = 2
        reached.value = 2
      } catch (e) {
        error.value = e
      } finally {
        editLoading.value = false
        busy.value = false
      }
    }
  },
  { immediate: true },
)
onBeforeRouteLeave(() => {
  searchController?.abort()
})
</script>
<template>
  <section class="page page-wide housing-page" :class="{ explorer: step === 1 }">
    <JourneyStepper
      :steps="['주소 선택', '주택 조건', '거래 비교', '월 부담 계산']"
      :current="step"
      :reachable="reached"
      @select="!editing && ($event === 1 ? (step = 1) : next())"
    />
    <div ref="heading" tabindex="-1" class="step-title">
      <button
        v-if="step === 2 && !editing"
        type="button"
        class="button button-secondary"
        @click="step = 1"
      >
        ← 주소 변경
      </button>
      <PageHeading
        :title="
          editing
            ? '집 카드 조건을 수정해요'
            : step === 1
              ? '어디에서 살고 싶으세요?'
              : '선택한 집의 조건을 알려주세요'
        "
        :description="
          step === 1
            ? '동네나 단지명을 검색하고 지도에서 아파트와 오피스텔을 선택하세요.'
            : form.addressText
        "
        :back="
          editing
            ? { name: 'home-detail', params: { homeCardId: route.params.homeCardId } }
            : step === 1
              ? { name: 'homes' }
              : null
        "
      />
    </div>
    <form key="address" v-if="step === 1" @submit.prevent="next">
      <div class="address-search-row">
        <div class="stack">
          <FormField
            @keydown.enter.prevent="!$event.isComposing && findAddress()"
            maxlength="100"
            v-model="search"
            label="주소 검색"
            placeholder="예: 대전 중구 태평동, 삼부2차아파트"
          /><button
            class="button button-secondary"
            type="button"
            :disabled="!search.trim() || searching"
            @click="findAddress()"
          >
            {{ searching ? '검색 중…' : '주소 찾기' }}
          </button>
        </div>
        <div class="lease-filter" role="group" aria-label="거래 유형">
          <button
            type="button"
            v-for="option in leaseOptions"
            :key="option.value"
            :aria-pressed="form.leaseType === option.value"
            @click="form.leaseType = option.value"
          >
            {{ option.label }}
          </button>
        </div>
        <div
          v-if="form.leaseType !== 'JEONSE'"
          class="budget-filter"
          role="group"
          aria-label="월 예산 필터"
        >
          <button
            v-for="option in budgetOptions"
            :key="String(option.value)"
            type="button"
            :aria-pressed="maxMonthlyBudget === option.value"
            @click="maxMonthlyBudget = option.value"
          >
            {{ option.label }}
          </button>
          <label v-if="maxMonthlyBudget" class="budget-only-toggle">
            <input v-model="budgetOnly" type="checkbox" />
            초과 숨기기
          </label>
        </div>
      </div>
      <p v-if="pendingPlace && !searching" role="status" class="notice">
        {{ pendingPlace.name }} · 아래에서 이 단지의 주소를 확인해 주세요.
      </p>
      <LoadingSkeleton
        v-if="searching && !mapAddress"
        layout="addresses"
        :count="3"
        label="주소를 검색하고 있어요."
      />
      <p v-if="searchError" role="status" class="notice">
        {{
          searchError.status === 502
            ? '주소 검색 서버에 연결할 수 없어요.'
            : '주소 자료를 불러오지 못했어요.'
        }}
        <button type="button" class="button button-secondary" @click="findAddress(pendingPlace)">
          다시 검색
        </button>
      </p>
      <p v-if="searched && !results.length && !searchError && !searching" role="status">
        검색 결과가 없어요. 도로명과 건물 번호를 확인해 주세요.
      </p>
      <ul v-if="results.length" class="address-results">
        <li v-for="item in results" :key="item.addressText">
          <button type="button" @click="choose(item)">
            <strong v-if="item.buildingName">{{ item.buildingName }} · </strong>{{ item.addressText
            }}<span v-if="item.roadAddressText"> ({{ item.roadAddressText }})</span>
          </button>
        </li>
      </ul>
      <div class="housing-layout" :class="{ empty: !form.addressText }">
        <div class="stack">
          <LocationMap
            ref="explorerMap"
            v-model:category="mapCategory"
            :address="mapAddress"
            :default-coordinates="defaultMapCoordinates"
            explore
            :property-type="mapCategory === 'OFFICETEL' ? 'OFFICETEL' : 'APARTMENT'"
            :lease-type="form.leaseType"
            :max-monthly-budget-manwon="maxMonthlyBudget"
            @select-dong="selectDong"
            @select-hex="selectHex"
            @select-place="selectPlace"
          />
          <section v-if="selectedDong" class="stack" aria-label="선택한 동의 실거래">
            <h2>{{ selectedDong.umdName }} 실거래</h2>
            <p class="muted">현재 매물 목록이 아닌 신고된 거래 내역입니다.</p>
            <ResourceState
              :has-content="Boolean(nearby.data.value?.items.length)"
              skeleton="table"
              :loading="nearby.loading.value"
              :error="nearby.error.value"
              @retry="nearby.reload"
            />
            <div
              v-skeleton="nearby.loading.value"
              v-for="item in nearby.data.value?.items || []"
              :key="item.id"
              class="detail-rows"
            >
              {{ item.dealDate }} · {{ item.areaM2 }}㎡ · 보증금 {{ item.depositManwon }}만 / 월세
              {{ item.monthlyRentManwon }}만
            </div>
            <div class="housing-actions">
              <button
                type="button"
                class="button button-secondary"
                :disabled="transactionPage === 0"
                @click="transactionPage--"
              >
                이전 거래</button
              ><button
                type="button"
                class="button button-primary"
                :disabled="!nearby.data.value?.hasMore"
                @click="transactionPage++"
              >
                다음 거래
              </button>
            </div>
          </section>
        </div>
        <div class="panel stack selection-panel" :key="building?.id || 'address'">
          <h2>{{ canAdvance ? form.cardLabel || '선택한 주소' : '주소를 선택해 주세요' }}</h2>
          <p v-if="canAdvance && form.cardLabel !== form.addressText">
            <strong>{{ form.addressText }}</strong>
          </p>
          <p v-if="!canAdvance" class="muted">검색 결과에서 주소를 선택해 주세요.</p>
          <section v-if="building && canAdvance" class="trade-preview" aria-live="polite">
            <span
              >{{ building.propertyType === 'OFFICETEL' ? '오피스텔' : '아파트' }} ·
              {{ form.leaseType === 'JEONSE' ? '전세' : '월세' }}</span
            >
            <template v-if="latest">
              <strong>보증금 {{ latest.depositManwon.toLocaleString() }}만 원</strong>
              <strong v-if="latest.monthlyRentManwon"
                >월 {{ latest.monthlyRentManwon.toLocaleString() }}만 원</strong
              >
              <p>{{ latest.areaM2 }}㎡ · {{ latest.dealDate }}</p>
              <small>국토교통부 · 같은 지번의 이번 달 최근 신고 거래</small>
              <button type="button" class="button button-secondary" @click="useLatest">
                이 거래 조건 가져오기
              </button>
            </template>
            <p v-else>
              {{
                building.trades
                  ? '이번 달 해당 조건의 신고 거래가 없어요.'
                  : '실거래 자료를 불러오지 못했어요.'
              }}
            </p>
          </section>
          <p v-else class="muted">
            {{
              canAdvance
                ? form.bun
                  ? '상세 지번을 확인했어요.'
                  : '지도에서 단지를 누르면 상세 주소와 신고 거래를 확인할 수 있어요.'
                : '단지명이나 도로명과 건물 번호로 검색해 보세요.'
            }}
          </p>
          <section v-if="selectedHex && !building" class="trade-preview hex-summary-panel" aria-live="polite">
            <div class="hex-summary-head">
              <strong>{{ selectedHex.dongs?.map((d) => d.umdName).slice(0, 3).join(' · ') || '선택한 생활권' }}</strong>
              <span
                v-if="selectedHex.budgetState && selectedHex.budgetState !== 'neutral'"
                class="budget-pill"
                :class="selectedHex.budgetState"
              >
                {{ selectedHex.budgetState === 'within' ? '예산 이내' : '예산 초과' }}
              </span>
            </div>
            <p class="muted">
              H3 Res {{ selectedHex.resolution }} · 실거래 {{ selectedHex.txCount }}건
            </p>
            <strong v-if="form.leaseType !== 'JEONSE' && selectedHex.medianRentManwon != null">
              중위 월세 {{ selectedHex.medianRentManwon.toLocaleString() }}만 원
            </strong>
            <strong v-else-if="selectedHex.medianDepositManwon != null">
              중위 보증금 {{ selectedHex.medianDepositManwon.toLocaleString() }}만 원
            </strong>
            <small v-if="selectedHex.p25RentManwon != null && selectedHex.p75RentManwon != null">
              월세 분포(p25–p75) {{ selectedHex.p25RentManwon }}–{{ selectedHex.p75RentManwon }}만 원
            </small>
            <button
              type="button"
              class="button button-secondary"
              @click="explorerMap?.zoomToHex(selectedHex)"
            >
              이 생활권 단지 보기 (확대)
            </button>
          </section>
          <div
            v-if="canAdvance && !building && displayedHighlights.length"
            class="recent-places"
          >
            <strong
              >주변 {{ mapCategory === 'APT' ? '아파트' : '오피스텔' }}
              {{ displayedHighlights.length }}곳</strong
            >
            <div class="place-scroll">
              <button
                v-for="place in displayedHighlights"
                type="button"
                :key="place.id"
                @click="explorerMap.pick(place)"
              >
                <span class="place-row-title">
                  <b>{{ place.name }} · {{ place.distanceMeters }}m</b>
                  <em
                    v-if="explorerMap.placeBudgetState(place) !== 'neutral'"
                    class="budget-pill"
                    :class="explorerMap.placeBudgetState(place)"
                  >
                    {{ explorerMap.placeBudgetState(place) === 'within' ? '예산 이내' : '예산 초과' }}
                  </em>
                </span>
                <small>{{ place.address }}</small>
                <template v-if="explorerMap.tradeFor(place)">
                  <span>{{ explorerMap.price(place) }}</span>
                  <small
                    >{{ explorerMap.tradeFor(place).areaM2 }}㎡ ·
                    {{ explorerMap.tradeFor(place).dealDate }}</small
                  >
                </template>
                <small v-else>{{
                  place.trades ? '이번 달 선택 조건의 거래 없음' : '거래 자료 미확인'
                }}</small>
              </button>
            </div>
          </div>
          <button type="submit" class="button button-primary" :disabled="!canAdvance">
            주택 조건 입력 →
          </button>
          <small class="muted">주소 출처 · 카카오 Local, OpenStreetMap</small>
          <details @input="manualAddress">
            <summary>검색이 안 되나요? 직접 입력</summary>
            <FormField
              v-model="form.addressText"
              label="주소"
              placeholder="실제 거주지를 입력하세요"
              required
            /><FormField
              v-model="form.umdName"
              label="법정동 이름"
              placeholder="예: 봉천동"
              required
            /><FormField
              v-model="form.bjdCode"
              label="법정동 코드 (10자리)"
              inputmode="numeric"
              pattern="[0-9]{10}"
              maxlength="10"
              required
              help="직접 입력할 때는 주소와 일치하는 코드를 확인하세요."
            />
          </details>
        </div>
      </div>
    </form>
    <LoadingSkeleton
      v-else-if="editLoading"
      layout="form"
      :rows="1"
      label="저장한 주택 조건을 불러오고 있어요."
    />
    <QuestionFlow
      v-else
      :busy="busy"
      @finish="auth.user && submit()"
      :questions="[
        '어떤 유형의 집인가요?',
        '어떤 계약을 알아보세요?',
        '전용면적은 얼마인가요?',
        '보증금은 얼마인가요?',
        ...(form.leaseType === 'JEONSE' ? [] : ['월세는 얼마인가요?']),
        '매달 관리비는 얼마인가요?',
      ]"
    >
      <template #default="{ index }">
        <details v-if="index === 0">
          <summary>{{ form.cardLabel || '집 이름 추가하기' }}</summary>
          <FormField
            v-model="form.cardLabel"
            label="집 이름"
            placeholder="내가 알아볼 수 있는 이름"
          />
        </details>
        <SelectField
          v-if="index === 0"
          v-model="form.propertyType"
          label="주택 유형"
          :options="propertyOptions"
          required
        /><SelectField
          v-if="index === 1"
          v-model="form.leaseType"
          label="계약 형태"
          :options="leaseOptions"
          required
        />
        <details v-if="index === 2 && form.propertyType" class="samples">
          <summary>{{ form.umdName }} 실거래에서 조건 가져오기</summary>
          <p>이번 달 같은 동에서 신고된 거래예요. 선택하면 면적과 금액을 채워 드려요.</p>
          <p v-if="samples.loading.value">거래를 찾고 있어요…</p>
          <p v-else-if="samples.error.value">거래를 불러올 수 없어 직접 입력이 필요해요.</p>
          <p v-else-if="!samples.data.value?.items.length">같은 조건의 거래가 없어요.</p>
          <button
            type="button"
            v-for="item in samples.data.value?.items"
            :key="item.id"
            @click="applyTrade(item, $event)"
          >
            <span
              ><strong>{{ item.buildingName || form.umdName }}</strong
              ><small>{{ item.areaM2 }}㎡ · {{ item.dealDate }}</small></span
            >
            <span class="price"
              >보증금 {{ Number(item.depositManwon).toLocaleString('ko-KR') }}만 원
              <small v-if="item.monthlyRentManwon"
                >월 {{ Number(item.monthlyRentManwon).toLocaleString('ko-KR') }}만 원</small
              ></span
            >
          </button>
        </details>
        <p class="notice" role="status" v-if="tradeNote">{{ tradeNote }}</p>
        <FormField
          v-if="index === 2"
          v-model.number="form.areaM2"
          label="전용면적 (㎡)"
          type="number"
          min="1"
          step="any"
          required
        /><FormField
          v-if="index === 3"
          v-model.number="form.depositManwon"
          label="보증금 (만원)"
          type="number"
          min="0"
          required
        /><FormField
          v-if="index === 4 && form.leaseType !== 'JEONSE'"
          v-model.number="form.monthlyRentManwon"
          label="월세 (만원)"
          type="number"
          min="0"
          required
        /><FormField
          v-if="index === (form.leaseType === 'JEONSE' ? 4 : 5)"
          v-model.number="form.maintenanceFeeManwon"
          label="관리비 (만원)"
          type="number"
          min="0"
          required
          placeholder="매물에 안내된 금액"
        />
        <template v-if="index === (form.leaseType === 'JEONSE' ? 4 : 5)"
          ><button
            type="button"
            class="button button-secondary"
            @click="form.maintenanceFeeManwon = 0"
          >
            관리비 없음 · 0원
          </button>
          <p
            class="cost"
            aria-live="polite"
            v-if="
              form.maintenanceFeeManwon !== '' &&
              (form.leaseType === 'JEONSE' || form.monthlyRentManwon !== '')
            "
          >
            월세와 관리비 합계
            <strong
              >{{
                (
                  (form.leaseType === 'JEONSE' ? 0 : Number(form.monthlyRentManwon)) +
                  Number(form.maintenanceFeeManwon)
                ).toLocaleString('ko-KR')
              }}만 원</strong
            >
            · 대출 이자 제외
          </p>
        </template>
        <ResourceState :error="error" /> </template
      ><template #finish
        ><button type="submit" v-if="auth.user" class="button button-primary" :disabled="busy">
          {{ busy ? '저장 중…' : '저장·비교' }}</button
        ><RouterLink
          v-else
          class="button button-primary"
          :to="{ name: 'login', query: { redirect: route.fullPath } }"
          >로그인하고 저장</RouterLink
        >
      </template></QuestionFlow
    >
  </section>
</template>

<style scoped>
.address-search-row {
  display: flex;
  align-items: end;
  gap: 16px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}
.address-search-row > .stack {
  flex: 1 1 420px;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: end;
  gap: 12px;
}
.address-search-row .notice {
  grid-column: 1 / -1;
}
@media (max-width: 600px) {
  .address-search-row > .stack {
    grid-template-columns: 1fr;
  }
}
.cost {
  padding: 16px;
  background: #f3f6ff;
  border-radius: 14px;
  margin-top: 16px;
}
.cost strong {
  color: #2146bc;
}
.step-title:focus {
  outline: none;
}
.housing-page:not(.explorer) .step-title {
  max-width: 640px;
  margin-inline: auto;
}
.samples {
  border: 1px solid var(--border);
  border-radius: 16px;
  padding: 0 16px;
  overflow-wrap: anywhere;
}
summary {
  cursor: pointer;
  font-weight: 650;
  color: var(--primary-text);
  padding: 12px 0;
}
summary:focus-visible,
.samples button:focus-visible {
  outline: 1.5px solid var(--primary-text);
  outline-offset: 1px;
  border-radius: 8px;
}
.samples summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 54px;
  list-style: none;
}
.samples summary::-webkit-details-marker {
  display: none;
}
.samples summary:after {
  content: '';
  width: 8px;
  height: 8px;
  border: solid currentColor;
  border-width: 0 2px 2px 0;
  transform: rotate(45deg);
  margin-right: 6px;
}
.samples[open] summary:after {
  transform: rotate(225deg);
}
.samples p,
.panel small,
.samples small {
  font-size: 14px;
  color: var(--muted);
  font-weight: 400;
}
.samples p {
  margin-bottom: 14px;
}
.samples button {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
  width: 100%;
  text-align: left;
  background: transparent;
  border: 0;
  border-top: 1px solid var(--border);
  padding: 16px 8px;
  color: inherit;
  font: inherit;
  cursor: pointer;
}
.samples button:hover,
.samples button:focus-visible {
  background: var(--primary-soft);
}
.samples small {
  display: block;
  margin-top: 4px;
}
.price {
  color: var(--primary-text);
  font-weight: 700;
  text-align: right;
  margin-left: auto;
  font-variant-numeric: tabular-nums;
}
.panel {
  min-width: 0;
}
.explorer {
  width: min(calc(100% - 32px), 1460px);
  max-width: none;
  padding-top: 20px;
}
.explorer .housing-layout {
  gap: 24px;
  margin-top: 8px;
}
@media (min-width: 901px) {
  .explorer .housing-layout {
    grid-template-columns: minmax(0, 2.2fr) minmax(286px, 1fr);
  }
}
@media (max-width: 900px) {
  .explorer .housing-layout {
    grid-template-columns: minmax(0, 1fr);
  }
  .explorer .housing-layout .panel {
    position: static;
  }
}
.lease-filter {
  display: flex;
  padding: 4px;
  background: #f2f4f7;
  border-radius: 12px;
}
.lease-filter button {
  background: transparent;
  border: 0;
  border-radius: 9px;
  padding: 0 24px;
  height: 42px;
  color: var(--muted);
  font-weight: 600;
}
.lease-filter button[aria-pressed='true'] {
  background: white;
  color: var(--primary-text);
  box-shadow: 0 1px 4px #182d491a;
}
.budget-filter {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}
.budget-filter button {
  border: 1px solid var(--border, #dce2eb);
  border-radius: 999px;
  background: white;
  color: var(--muted);
  font-size: 13px;
  font-weight: 600;
  padding: 7px 13px;
  cursor: pointer;
}
.budget-filter button[aria-pressed='true'] {
  background: #2563eb;
  border-color: #2563eb;
  color: white;
}
.budget-only-toggle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: var(--muted);
  margin-left: 4px;
}
.hex-summary-head,
.place-row-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}
.budget-pill {
  font-style: normal;
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 999px;
  white-space: nowrap;
}
.budget-pill.within {
  background: #dbeafe;
  color: #1d4ed8;
}
.budget-pill.over {
  background: #f1f5f9;
  color: #475569;
}
.selection-panel {
  align-self: start;
  word-break: keep-all;
}
.recent-places {
  display: grid;
  gap: 8px;
}
.place-scroll {
  max-height: clamp(200px, 34vh, 420px);
  overflow-y: auto;
  scrollbar-gutter: stable;
}
.recent-places small {
  font-size: 14px;
  color: var(--muted);
}
.recent-places button {
  width: 100%;
  display: grid;
  gap: 4px;
  text-align: left;
  border: 0;
  border-bottom: 1px solid var(--border);
  padding: 10px 4px;
  background: white;
  color: var(--text);
}
.recent-places button:hover {
  background: var(--primary-soft);
}
.recent-places span {
  font-weight: 700;
  color: var(--primary-text);
}
.trade-preview {
  display: grid;
  gap: 10px;
  padding-block: 18px;
  border-block: 1px solid var(--border);
}
.trade-preview strong {
  font-size: 22px;
  color: var(--primary-text);
}
.trade-preview small,
.trade-preview span {
  color: var(--muted);
  font-size: 14px;
}
@media (prefers-reduced-motion: no-preference) {
  .selection-panel {
    animation: show-selection 260ms ease-out;
  }
  @keyframes show-selection {
    from {
      transform: translateX(12px);
      opacity: 0;
    }
  }
}
@media (min-width: 801px) {
  .housing-layout .panel {
    position: sticky;
    top: 96px;
  }
}
.housing-form > .muted {
  margin-bottom: 22px;
}
@media (prefers-reduced-motion: no-preference) {
  form,
  .address-results,
  .panel > h2 {
    animation: arrive 0.3s ease-out;
  }
  @keyframes arrive {
    from {
      opacity: 0.3;
      transform: translateY(9px);
    }
  }
}
</style>
