<script setup>
import LoadingSkeleton from '../../components/common/LoadingSkeleton.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, nextTick, ref, watch } from 'vue'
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
  transactionPage = ref(0)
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
const form = store.home
const step = ref(1),
  reached = ref(1),
  search = ref(''),
  results = ref([]),
  busy = ref(false),
  error = ref(null),
  searchError = ref(null),
  saved = ref(false),
  editLoading = ref(false)
const editing = computed(() => Boolean(route.params.homeCardId))
const keyFor = createRequestKeys()
const canAdvance = computed(
  () => form.addressText.trim() && /^\d{10}$/.test(form.bjdCode) && form.umdName.trim(),
)
const searching = ref(false)
const searched = ref(false)
watch(search, () => {
  searchController?.abort()
  results.value = []
  searched.value = searching.value = false
  searchError.value = null
})
let searchController
async function findAddress() {
  searchController?.abort()
  if (!search.value.trim()) return
  searching.value = true
  results.value = []
  searchController = new AbortController()
  const signal = searchController.signal
  searchError.value = null
  try {
    const response = await searchAddresses(search.value.trim(), signal)
    if (!signal.aborted) {results.value = response.items; searched.value = true}
  } catch (e) {
    if (!signal.aborted) searchError.value = e
  } finally {
    if (!signal.aborted) searching.value = false
  }
}
async function selectPlace(place) {
  search.value = place.name
  await nextTick()
  await findAddress()
}
function choose(item) {
  Object.assign(form, item, { bun: item.bun || null, ji: item.ji || null })
  search.value = item.addressText
}
function next() {
  if (canAdvance.value) {
    form.sggCode = form.bjdCode.slice(0, 5)
    form.bjdongCode = form.bjdCode.slice(5)
    step.value = 2
    reached.value = 2
  }
}
async function submit() {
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
    saved.value = true
    await router.push({ name: 'home-detail', params: { homeCardId: result.card.homeCardId } })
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
  <section class="page page-wide housing-page">
    <JourneyStepper
      :steps="['지역 선택', '주택 조건', '비교·지출', '계약 등록']"
      :current="step"
      :reachable="reached"
      @select="!editing && (step = $event)"
    /><PageHeading
      :title="
        editing
          ? '집 카드 조건을 수정해요'
          : step === 1
            ? '어디에서 살고 싶으세요?'
            : '선택한 집의 조건을 알려주세요'
      "
      :description="
        step === 1
          ? '도로명이나 아파트명을 검색하고 지도에서 위치를 확인하세요.'
          : form.addressText
      "
      :back="
        editing
          ? { name: 'home-detail', params: { homeCardId: route.params.homeCardId } }
          : { name: 'homes' }
      "
    />
    <form v-if="step === 1" @submit.prevent="next">
      <div class="address-search-row">
        <div class="stack">
          <p v-if="auth.developerMode" class="notice">주소 검색과 지도는 상단에서 실제 API로 전환한 뒤 이용해 주세요.</p>
          <FormField @keydown.enter.prevent="!$event.isComposing && !auth.developerMode && findAddress()" maxlength="100" v-model="search" label="주소 검색" placeholder="아파트명·도로명·지번 주소" /><button
            class="button button-secondary"
            type="button"
            :disabled="!search.trim() || searching || auth.developerMode"
            @click="findAddress"
          >
            {{ searching ? '검색 중…' : '주소 찾기' }}
          </button>
        </div>
      </div>
      <LoadingSkeleton v-if="searching" layout="addresses" :count="3" label="주소를 검색하고 있어요." />
      <p v-if="searchError" role="status" class="notice">
        주소 자료를 불러오지 못했어요. 아래에서 주소를 직접 입력할 수 있습니다.
      </p>
      <p v-if="searched && !results.length && !searchError && !searching" role="status">검색 결과가 없어요. 도로명과 건물 번호를 확인해 주세요.</p>
      <ul v-if="results.length" class="address-results">
        <li v-for="item in results" :key="item.addressText">
          <button type="button" @click="choose(item)"><strong v-if="item.buildingName">{{ item.buildingName }} · </strong>{{ item.addressText }}<span v-if="item.roadAddressText"> ({{ item.roadAddressText }})</span></button>
        </li>
      </ul>
      <div class="housing-layout">
        <div class="stack">
          <LocationMap
            :address="form.addressText"
            explore
            property-type="ALL"
            :lease-type="form.leaseType"
            @select-dong="selectDong"
            @select-place="selectPlace"
          />
          <section v-if="selectedDong" class="stack" aria-label="선택한 동의 실거래">
            <h2>{{ selectedDong.umdName }} 실거래</h2>
            <p class="muted">현재 매물 목록이 아닌 신고된 거래 내역입니다.</p>
            <ResourceState :has-content="Boolean(nearby.data.value?.items.length)" skeleton="table"
              :loading="nearby.loading.value"
              :error="nearby.error.value"
              @retry="nearby.reload"
            />
            <div v-skeleton="nearby.loading.value" v-for="item in nearby.data.value?.items || []" :key="item.id" class="detail-rows">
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
        <div class="panel stack">
          <h2>선택한 주소</h2>
          <p v-if="form.addressText"><strong>{{ form.addressText }}</strong><br />{{ form.umdName }}</p>
          <p v-else class="muted">검색 결과에서 주소를 선택해 주세요.</p>
          <p class="muted">검색: OpenStreetMap · Photon/Nominatim. 법정동 코드는 국내 주소 자료로 검증합니다.</p>
          <details>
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
      <div class="housing-actions">
        <RouterLink class="button button-secondary" :to="{ name: 'homes' }">취소</RouterLink
        ><button class="button button-primary" :disabled="!canAdvance">다음</button>
      </div>
    </form>
    <LoadingSkeleton v-else-if="editLoading" layout="form" :rows="7" label="저장한 주택 조건을 불러오고 있어요." /><form v-else @submit.prevent="submit" class="housing-form">
      <div class="form-columns">
        <FormField
          v-model="form.cardLabel"
          label="집 이름"
          placeholder="내가 알아볼 수 있는 이름"
        /><SelectField
          v-model="form.propertyType"
          label="주택 유형"
          :options="propertyOptions"
          required
        /><SelectField
          v-model="form.leaseType"
          label="계약 형태"
          :options="leaseOptions"
          required
        /><FormField
          v-model.number="form.areaM2"
          label="전용면적 (㎡)"
          type="number"
          min="1"
          step="0.01"
          required
        /><FormField
          v-model.number="form.depositManwon"
          label="보증금 (만원)"
          type="number"
          min="0"
          required
        /><FormField
          v-if="form.leaseType !== 'JEONSE'"
          v-model.number="form.monthlyRentManwon"
          label="월세 (만원)"
          type="number"
          min="0"
          required
        /><FormField
          v-model.number="form.maintenanceFeeManwon"
          label="관리비 (만원)"
          type="number"
          min="0"
          required
          help="관리비가 없다면 0을 입력해 주세요."
        />
      </div>
      <ResourceState :error="error" @retry="submit" />
      <div class="housing-actions">
        <button
          type="button"
          class="button button-secondary"
          @click="
            editing
              ? router.push({
                  name: 'home-detail',
                  params: { homeCardId: route.params.homeCardId },
                })
              : (step = 1)
          "
        >
          {{ editing ? '취소' : '이전' }}</button><button
          v-if="auth.user"
          class="button button-primary"
          :disabled="busy"
        >
          {{ busy ? '저장 중…' : '저장·비교' }}</button
        ><RouterLink
          v-else
          class="button button-primary"
          :to="{ name: 'login', query: { redirect: route.fullPath } }"
          >로그인하고 저장</RouterLink
        >
      </div>
    </form>
  </section>
</template>

<style scoped>
.address-search-row { max-width: 760px; margin-bottom: 20px; }
.address-search-row > .stack { display: grid; grid-template-columns: minmax(0, 1fr) auto; align-items: end; gap: 12px; }
.address-search-row .notice { grid-column: 1 / -1; }
@media (max-width: 600px) { .address-search-row > .stack { grid-template-columns: 1fr; } }
</style>
