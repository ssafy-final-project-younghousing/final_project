<script setup>
import SupportHomeContext from '../../components/housing/SupportHomeContext.vue'
import { vSkeleton } from '../../directives/skeleton.js'
import { reactive, ref, computed, onScopeDispose } from 'vue'
import { useHousingStore } from '../../stores/housing.js'
import { comparePolicies } from '../../api/support.js'
import SupportConditionsForm from '../../components/housing/SupportConditionsForm.vue'
import PageHeading from '../../components/housing/PageHeading.vue'
import ResourceState from '../../components/common/ResourceState.vue'
import { stateLabel } from '../../utils/housing.js'
const store = useHousingStore(),
  baseline = JSON.parse(JSON.stringify(store.supportProfile)),
  scenario = reactive(JSON.parse(JSON.stringify(baseline))),
  result = ref(null),
  error = ref(null),
  busy = ref(false)
let controller
const changes = computed(() =>
  Object.fromEntries(
    Object.entries(scenario).filter(
      ([key, value]) => JSON.stringify(value) !== JSON.stringify(baseline[key]),
    ),
  ),
)
async function compare() {
  controller?.abort()
  controller = new AbortController()
  const signal = controller.signal
  busy.value = true
  error.value = null
  try {
    const response = await comparePolicies(
      { baseline, changes: changes.value, page: 0, size: 50 },
      signal,
    )
    if (!signal.aborted) result.value = response
  } catch (e) {
    if (!signal.aborted) error.value = e
  } finally {
    if (!signal.aborted) busy.value = false
  }
}
function reset() {
  controller?.abort()
  busy.value = false
  Object.assign(scenario, JSON.parse(JSON.stringify(baseline)))
  result.value = null
  error.value = null
}
onScopeDispose(() => controller?.abort())
</script>
<template>
  <section class="page page-wide housing-page"><SupportHomeContext/>
    <PageHeading
      title="조건이 달라지면?"
      description="현재 조건은 유지한 채 가정해 볼 수 있어요. 저장된 프로필은 바뀌지 않습니다."
      :back="{ name: 'policies' }"
    />
    <form @submit.prevent="compare">
      <SupportConditionsForm :values="scenario" />
      <div class="housing-actions">
        <button type="button" class="button button-secondary" @click="reset">초기화</button
        ><button class="button button-primary" :disabled="busy">
          {{ busy ? '비교 중…' : '비교하기' }}
        </button>
      </div>
    </form>
    <ResourceState skeleton="policies" :loading="busy" :has-content="Boolean(result)" :error="error" label="조건별 정책을 비교하고 있어요." @retry="compare" />
    <section v-skeleton="busy" v-if="result" class="housing-section stack" aria-live="polite">
      <PageHeading
        :title="
          result.status === 'NO_CHANGE'
            ? '변경한 조건이 없어요'
            : result.status === 'INCOMPLETE'
              ? '확인할 정책 자료가 부족해요'
              : '조건에 따라 이렇게 달라져요'
        "
        description="조건을 충족할 가능성을 비교한 결과이며 최종 자격은 원문 확인이 필요합니다."
      />
      <div v-if="result.status !== 'NO_CHANGE'" class="housing-comparison-counts">
        <div
          v-for="(label, key) in {
            newLikely: '새로 해당',
            lostLikely: '해당 제외',
            reviewRequired: '추가 확인',
            unchanged: '변경 없음',
          }"
          :key="key"
        >
          <small>{{ label }}</small><strong>{{ result.counts[key] }}건</strong>
        </div>
      </div>
      <article v-for="item in result.items" :key="item.policyId" class="housing-support-item">
        <h2>{{ item.title }}</h2>
        <p>
          {{ stateLabel(item.beforeState) }} → <strong>{{ stateLabel(item.afterState) }}</strong>
        </p>
        <dl class="detail-rows">
          <div v-for="rule in item.ruleDiffs" :key="rule.ruleKey">
            <dt>{{ rule.ruleKey }}</dt>
            <dd>{{ rule.before }} → {{ rule.after }}</dd>
          </div>
        </dl>
        <RouterLink
          class="button button-outline"
          :to="{
            name: 'policy-detail',
            params: { policyId: item.policyId },
            query: { version: item.policyVersionId },
          }"
          >정책과 변경 근거 확인</RouterLink
        >
      </article>
      <p v-if="result.status === 'INCOMPLETE'" class="notice">
        확인된 카탈로그가 없어 자격이나 혜택 수를 추정하지 않았어요.
      </p>
    </section>
  </section>
</template>
