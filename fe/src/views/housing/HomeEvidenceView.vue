<script setup>
import { homeName } from '../../utils/homeDisplay.js'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getHome, getBuilding, getTransactions, searchAddresses } from '../../api/housing.js'
import { useResource } from '../../composables/useResource.js'
import ResourceState from '../../components/common/ResourceState.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import { manwon } from '../../utils/housing.js'
function shortenPeriod() {
  months.value = months.value > 3 ? 3 : 1
  page.value = 0
}
const route = useRoute(),
  page = ref(0),
  months = ref(12)
const home = useResource(
  (id, signal) => getHome(id, signal),
  () => route.params.homeCardId,
)
const card = computed(() => home.data.value?.card)
const parcel = ref(null)
const address = ref('')
const lookup = useResource(
  (q, signal) => (q ? searchAddresses(q, signal) : null),
  () => address.value,
)
const allAreas = ref(false)
const building = useResource(
  (c, signal) =>
    c?.bun
      ? getBuilding(
          {
            sggCode: c.sggCode,
            bjdongCode: c.bjdongCode,
            platGbCd: c.platGbCd || '0',
            bun: c.bun,
            ji: c.ji,
          },
          signal,
        )
      : null,
  () => parcel.value || card.value,
)
const transactions = useResource(
  (key, signal) =>
    card.value
      ? getTransactions(
          card.value.bjdCode,
          {
            propertyType: card.value.propertyType,
            leaseType: card.value.leaseType,
            areaM2: allAreas.value ? null : card.value.areaM2,
            months: months.value,
            page: page.value,
            size: 20,
          },
          signal,
        )
      : null,
  () => [card.value, page.value, months.value, allAreas.value],
)
</script>
<template>
  <section class="page page-wide housing-page">
    <PageHeading
      title="거래 근거와 건물 정보"
      description="같은 동의 주택 유형과 계약 형태를 기준으로 비교합니다."
      :back="{ name: 'home-detail', params: { homeCardId: route.params.homeCardId } }"
    /><ResourceState
      :has-content="Boolean(home.data.value)"
      skeleton="evidence"
      :loading="home.loading.value"
      :error="home.error.value"
      @retry="home.reload"
    />
    <div v-skeleton="home.loading.value" v-if="card" class="housing-evidence-layout">
      <section class="stack">
        <h2>건축물대장 요약</h2>
        <ResourceState
          :has-content="Boolean(building.data.value)"
          skeleton="rows"
          :loading="building.loading.value"
          :error="building.error.value"
          @retry="building.reload"
        />
        <div v-if="!card.bun" class="stack">
          <p class="notice">
            저장한 주소에 지번이 없어요. 같은 동의 건물을 선택하면 여기서 대장을 조회할 수 있어요.
          </p>
          <form
            class="stack"
            @submit.prevent="
              address === $event.target.elements.q.value.trim()
                ? lookup.reload()
                : (address = $event.target.elements.q.value.trim())
            "
          >
            <label
              >단지명 또는 도로명과 건물 번호<input
                name="q"
                @input="address = ''"
                :value="homeName(card)"
                maxlength="100"
                required
            /></label>
            <button class="button button-secondary" :disabled="lookup.loading.value">
              상세 주소 찾기
            </button>
          </form>
          <p v-if="lookup.error.value" role="alert">주소 검색에 실패했어요. 다시 검색해 주세요.</p>
          <p
            v-if="
              lookup.data.value &&
              !lookup.data.value.items.some((i) => i.bun && i.bjdCode === card.bjdCode)
            "
          >
            같은 동의 상세 주소가 없어요. 건물 번호를 확인해 주세요.
          </p>
          <button
            class="button button-secondary"
            v-for="item in lookup.data.value?.items.filter(
              (i) => i.bun && i.bjdCode === card.bjdCode,
            )"
            :key="item.addressText"
            @click="parcel = item"
            :aria-pressed="parcel === item"
          >
            {{ item.buildingName }} {{ item.addressText }}
          </button>
          <strong v-if="parcel">조회 지번 · {{ parcel.addressText }}</strong>
        </div>
        <dl v-skeleton="building.loading.value" v-if="building.data.value" class="detail-rows">
          <div
            v-for="(value, key) in {
              건물명: building.data.value.buildingName,
              주용도: building.data.value.mainPurposeName,
              구조: building.data.value.structureName,
              사용승인: building.data.value.useApprovalYmd,
              지상층수: building.data.value.groundFloors,
              지하층수: building.data.value.undergroundFloors,
              세대수: building.data.value.householdCnt,
              연면적:
                building.data.value.totalAreaM2 == null
                  ? null
                  : building.data.value.totalAreaM2 + '㎡',
              대지면적:
                building.data.value.platAreaM2 == null
                  ? null
                  : building.data.value.platAreaM2 + '㎡',
            }"
            :key="key"
          >
            <dt>{{ key }}</dt>
            <dd>{{ value ?? '확인 필요' }}</dd>
          </div>
        </dl>
        <p class="housing-caption muted">
          {{ building.data.value?.noticeMessage || '위반 여부 등은 원문 확인이 필요합니다.' }}
        </p>
        <a href="https://www.eais.go.kr/" target="_blank" rel="noopener noreferrer"
          >세움터에서 대장 확인 ↗</a
        >
      </section>
      <section class="stack">
        <div class="section-heading">
          <h2>주변 실거래</h2>
          <label
            >조회 기간
            <select v-model.number="months" @change="page = 0">
              <option :value="1">1개월</option>
              <option :value="3">3개월</option>
              <option :value="6">6개월</option>
              <option :value="12">12개월</option>
              <option :value="24">24개월</option>
            </select></label
          >
        </div>
        <label
          ><input type="checkbox" v-model="allAreas" @change="page = 0" /> {{ card.umdName }} 전체
          면적 보기</label
        >
        <div v-if="transactions.error.value?.status === 503" class="notice stack" role="status">
          <p>
            {{ card.umdName }} {{ months }}개월 거래 자료를 불러오지 못했어요. 기간 중 일부 자료가
            누락되면 전체 통계를 표시할 수 없어요.
          </p>
          <button v-if="months > 1" class="button button-secondary" @click="shortenPeriod">
            최근 {{ months > 3 ? 3 : 1 }}개월 조회
          </button>
          <button class="button button-secondary" @click="transactions.reload">다시 시도</button>
          <RouterLink :to="{ name: 'expenses', params: { homeCardId: card.homeCardId } }"
            >내 조건으로 월 부담 계산 →</RouterLink
          >
        </div>
        <ResourceState
          v-else
          :has-content="Boolean(transactions.data.value)"
          skeleton="table"
          :loading="transactions.loading.value"
          :error="transactions.error.value"
          @retry="transactions.reload"
        />
        <div
          class="skeleton-inline"
          v-skeleton="transactions.loading.value"
          v-if="transactions.data.value"
        >
          <div class="housing-table-wrap">
            <table>
              <thead>
                <tr>
                  <th>계약일</th>
                  <th>전용면적</th>
                  <th>보증금</th>
                  <th>월세</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(item, i) in transactions.data.value.items" :key="item.id || i">
                  <td>{{ item.dealDate }}</td>
                  <td>{{ item.areaM2 }}㎡</td>
                  <td>{{ manwon(item.depositManwon) }}</td>
                  <td>{{ manwon(item.monthlyRentManwon) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
          <p v-if="!transactions.data.value.items.length" class="notice">
            비교할 거래가 부족해요. 조회 기간을 넓혀보세요.
          </p>
          <div class="housing-actions">
            <button v-if="page > 0" class="button button-secondary" @click="page--">
              이전 거래</button
            ><button
              v-if="transactions.data.value.hasMore"
              class="button button-primary"
              @click="page++"
            >
              거래 더 보기
            </button>
          </div>
        </div>
      </section>
    </div>
  </section>
</template>

<style scoped>
select,
input[name='q'] {
  font: inherit;
  border: 1px solid #cad4e2;
  border-radius: 10px;
  padding: 10px;
  background: white;
  color: inherit;
}
input[name='q'] {
  width: 100%;
  margin-top: 8px;
}
.section-heading {
  flex-wrap: wrap;
  gap: 12px;
}
[aria-pressed='true'] {
  outline: 2px solid var(--primary);
}
</style>
