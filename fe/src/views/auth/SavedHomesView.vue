<script setup>
import { vSkeleton } from '../../directives/skeleton.js'
import { computed, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import { deleteHome, listHomes } from '../../api/housing.js'
import { useResource } from '../../composables/useResource.js'
import { useHousingStore } from '../../stores/housing.js'
import HomeCard from '../../components/housing/HomeCard.vue'
import ConfirmDialog from '../../components/common/ConfirmDialog.vue'
import ResourceState from '../../components/common/ResourceState.vue'
const route = useRoute(),
  router = useRouter(),
  store = useHousingStore()
const page = ref(0)
const { data, loading, error, reload } = useResource(
  (value, signal) => listHomes(signal, value),
  () => page.value,
)
const selectingForLease = computed(() => route.query.for === 'lease')
const dialog = ref(null),
  selected = ref(null),
  pending = ref(false),
  failure = ref('')
function select(home) {
  store.selectedHomeId = home.homeCardId
  router.push(
    selectingForLease.value
      ? { name: 'lease-new', query: { homeCardId: home.homeCardId } }
      : { name: 'home-detail', params: { homeCardId: home.homeCardId } },
  )
}
function confirm(home) {
  selected.value = home
  failure.value = ''
  dialog.value.open()
}
async function remove() {
  if (pending.value) return
  pending.value = true
  try {
    await deleteHome(selected.value.homeCardId)
    dialog.value.close()
    await reload()
  } catch (error) {
    failure.value = error.message
  } finally {
    pending.value = false
  }
}
</script>
<template>
  <section class="page page-wide">
    <p class="breadcrumb">
      <RouterLink :to="{ name: selectingForLease ? 'leases' : 'profile' }">이전</RouterLink>
    </p>
    <h1>{{ selectingForLease ? '계약을 등록할 집을 선택하세요' : '저장한 집' }}</h1>
    <p class="page-intro muted">
      {{
        selectingForLease
          ? '저장한 집의 조건을 불러와 실제 계약을 등록해요.'
          : '살펴볼 집을 선택하고 같은 기준으로 비교해 보세요.'
      }}
    </p>
    <ResourceState :has-content="Boolean(data)" skeleton="homes"  :loading="loading" :error="error" @retry="reload" />
    <div v-skeleton="loading" v-if="(data) && !(error)" class="saved-homes-grid">
      <article v-for="home in data?.items || []" :key="home.homeCardId" class="stack saved-home">
        <HomeCard :card="home" />
        <div class="button-row">
          <button class="button button-primary" type="button" @click="select(home)">
            {{ selectingForLease ? '이 집으로 계약 등록' : '이 집 선택' }}</button><RouterLink
            class="button button-secondary"
            :to="{ name: 'home-edit', params: { homeCardId: home.homeCardId } }"
            >조건 수정</RouterLink
          >
        </div>
        <button class="housing-text-action" type="button" @click="confirm(home)">카드 삭제</button>
      </article>
      <div v-if="!data?.items?.length" class="stack">
        <h2>아직 저장한 집이 없어요</h2>
        <p class="muted">주소를 검색해 집을 저장한 뒤 계약을 연결하세요.</p>
      </div>
    </div>
    <nav v-if="page > 0 || data?.hasMore" class="button-row" aria-label="저장한 집 페이지">
      <button class="button button-secondary" :disabled="page === 0" @click="page--">이전</button
      ><button class="button button-secondary" :disabled="!data?.hasMore" @click="page++">
        다음
      </button>
    </nav>
    <div class="flow-actions">
      <RouterLink class="button button-secondary" :to="{ name: 'home-new' }"
        >새 집 카드 추가</RouterLink
      >
    </div>
    <ConfirmDialog
      ref="dialog"
      title="집 카드를 삭제할까요?"
      :pending="pending"
      :error="failure"
      @confirm="remove"
      >기존 계약과 반환 기록은 유지됩니다.</ConfirmDialog
    >
  </section>
</template>
<style scoped>
.saved-homes-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 24px;
}
.saved-home .button-row {
  margin-top: 0;
  padding-top: 0;
  border: 0;
}
@media (max-width: 720px) {
  .saved-homes-grid {
    grid-template-columns: 1fr;
  }
}
</style>
