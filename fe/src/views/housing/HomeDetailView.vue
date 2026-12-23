<script setup>
import { cleanAddress, homeName } from '../../utils/homeDisplay.js'
import RegionalSupportLink from '../../components/housing/RegionalSupportLink.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import { getHome, compareHome, deleteHome } from '../../api/housing.js'
import { useResource } from '../../composables/useResource.js'
import { useHousingStore } from '../../stores/housing.js'
import ResourceState from '../../components/common/ResourceState.vue'
import ConfirmDialog from '../../components/common/ConfirmDialog.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import { manwon } from '../../utils/housing.js'
import LocationMap from '../../components/housing/LocationMap.vue'
const route = useRoute(),
  router = useRouter(),
  store = useHousingStore()
const id = computed(() => route.params.homeCardId)
const detail = useResource(
  (value, signal) => getHome(value, signal),
  () => id.value,
)
const comparison = useResource(
  (value, signal) => compareHome(value, signal),
  () => id.value,
)
const mapOpen = ref(false)
const deleting = ref(false),
  confirmDelete = ref(null),
  deleteError = ref(null)
const card = computed(() => detail.data.value?.card)
onBeforeRouteLeave((to) => {
  if (to.name === 'policies' && card.value) store.exploreSupport(card.value, route.fullPath)
})
watch(card, (value) => {
  if (value) {
    store.expense.monthlyRentManwon = value.monthlyRentManwon
    store.expense.maintenanceFeeManwon = value.maintenanceFeeManwon
  }
})
async function remove() {
  deleting.value = true
  try {
    await deleteHome(id.value)
    await router.push({ name: 'homes' })
  } catch (e) {
    deleteError.value = e
  } finally {
    deleting.value = false
  }
}
</script>
<template>
  <section class="page page-wide housing-page">
    <ResourceState
      :has-content="Boolean(detail.data.value)"
      skeleton="home-detail"
      :loading="detail.loading.value"
      :error="detail.error.value"
      @retry="detail.reload"
    />
    <div class="skeleton-inline" v-skeleton="detail.loading.value" v-if="card">
      <PageHeading
        :title="homeName(card)"
        :description="
          homeName(card) === cleanAddress(card.addressText)
            ? '저장한 집'
            : cleanAddress(card.addressText)
        "
        :back="{ name: 'homes' }"
      />
      <div class="housing-layout">
        <div class="stack">
          <div class="section-heading">
            <div>
              <h2>보증금 {{ manwon(card.depositManwon) }}</h2>
              <p>
                월세 {{ manwon(card.monthlyRentManwon) }} · 관리비
                {{ manwon(card.maintenanceFeeManwon) }}
              </p>
            </div>
            <RouterLink
              class="button button-outline"
              :to="{ name: 'home-edit', params: { homeCardId: id } }"
              >조건 수정</RouterLink
            >
          </div>
          <section class="housing-section stack">
            <h2>주변 거래와 비교</h2>
            <p class="notice" role="status" v-if="comparison.error.value?.status === 503">
              주변 시세를 계산할 자료를 불러오지 못했어요. 아래 상세 화면에서 조회 기간을 바꾸거나
              월 부담을 먼저 계산해 보세요.
            </p>
            <ResourceState
              v-else
              :has-content="Boolean(comparison.data.value)"
              skeleton="stats"
              :loading="comparison.loading.value"
              :error="comparison.error.value"
              @retry="comparison.reload"
            />
            <div
              class="skeleton-inline"
              v-skeleton="comparison.loading.value"
              v-if="comparison.data.value"
            >
              <p v-if="comparison.data.value.status !== 'NORMAL'" class="notice">
                비교할 거래 자료가 아직 충분하지 않아요. 입력한 조건의 월 부담은 계산할 수 있어요.
              </p>
              <div v-else class="housing-stats">
                <div>
                  <small>내 월세</small><strong>{{ manwon(card.monthlyRentManwon) }}</strong>
                </div>
                <div>
                  <small>주변 중앙값</small
                  ><strong>{{ manwon(comparison.data.value.summary?.rentMedianManwon) }}</strong>
                </div>
                <div>
                  <small>거래 표본</small><strong>{{ comparison.data.value.sampleCount }}건</strong>
                </div>
              </div>
            </div>
            <RouterLink
              class="button button-primary"
              :to="{ name: 'home-evidence', params: { homeCardId: id } }"
              >거래 근거와 건물 상세</RouterLink
            >
          </section>
          <details @toggle="mapOpen = $event.target.open">
            <summary>주변 지도와 생활 시설 보기</summary>
            <LocationMap v-if="mapOpen" :address="cleanAddress(card.addressText)" />
          </details>
        </div>
        <aside class="panel stack">
          <RegionalSupportLink :address="card.addressText" />
          <h2>
            {{ detail.data.value.latestExpenseSummary ? '예상 월 부담' : '월세와 관리비 합계' }}
          </h2>
          <strong class="housing-number">{{
            detail.data.value.latestExpenseSummary
              ? manwon(detail.data.value.latestExpenseSummary.totalMonthlyBurdenManwon)
              : manwon(Number(card.monthlyRentManwon) + Number(card.maintenanceFeeManwon))
          }}</strong>
          <p v-if="detail.data.value.latestExpenseSummary" class="muted">
            월세·관리비·대출 납입액 포함
          </p>
          <RouterLink
            class="button button-primary"
            :to="{ name: 'expenses', params: { homeCardId: id } }"
            >월 부담 계산</RouterLink
          ><RouterLink
            v-if="detail.data.value.latestExpenseSummary"
            class="button button-outline"
            :to="{ name: 'expense-history', params: { homeCardId: id } }"
            >저장한 계산 이력</RouterLink
          >
          <RouterLink
            class="housing-text-action"
            :to="{ name: 'housing-consult', params: { homeCardId: id } }"
            >주거비 상담 →</RouterLink
          >
          <hr />
          <h3>이미 계약하셨나요?</h3>
          <RouterLink
            class="button button-outline"
            :to="{ name: 'lease-new', query: { homeCardId: id, from: 'home' } }"
            >계약서 정보 등록</RouterLink
          >
        </aside>
      </div>
      <button class="housing-text-action danger" type="button" @click="confirmDelete.open()">
        집 카드 삭제
      </button>
      <ConfirmDialog
        ref="confirmDelete"
        title="집 카드를 삭제할까요?"
        :pending="deleting"
        :error="deleteError?.message || ''"
        @confirm="remove"
        >기존 계약과 반환 기록은 유지됩니다.</ConfirmDialog
      >
    </div>
  </section>
</template>
