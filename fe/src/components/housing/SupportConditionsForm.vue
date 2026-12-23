<script setup>
import { onScopeDispose, ref, computed, watch } from 'vue'
import SelectField from './SelectField.vue'
import FormField from '../common/FormField.vue'
import { SIDO_OPTIONS, sigunguOptionsFor } from '../../utils/koreaRegions.js'

const values = defineModel('values', { type: Object, required: true })
const props = defineProps({
  skipRegion: Boolean,
  conversational: { type: Boolean, default: false },
})
const emit = defineEmits(['complete', 'readyChange', 'stepChange'])

const ages = [
  { value: 'UNDER_19', label: '19세 미만', desc: '청소년·미성년' },
  { value: 'AGE_19_34', label: '19~34세', desc: '청년 지원 핵심 구간' },
  { value: 'AGE_35_39', label: '35~39세', desc: '지자체 청년 확대 구간' },
  { value: 'AGE_40_PLUS', label: '40세 이상', desc: '일반·가구 지원 대상' },
]
const households = [
  { value: 'YOUTH_SINGLE', label: '청년 1인 가구', desc: '혼자 사는 청년' },
  { value: 'SINGLE', label: '1인 가구', desc: '일반 1인 가구' },
  { value: 'NEWLYWED', label: '신혼부부', desc: '혼인 7년 이내·예비부부' },
  { value: 'MULTI_CHILD', label: '다자녀 가구', desc: '미성년 자녀 2인 이상' },
  { value: 'GENERAL', label: '일반 가구', desc: '그 외 가구 형태' },
]
const incomes = [
  { value: 'BELOW_50', label: '50% 이하', desc: '주거급여 등 기초 지원 구간' },
  { value: 'BETWEEN_50_100', label: '50~100%', desc: '청년 월세·전세 지원 핵심 구간' },
  { value: 'BETWEEN_100_150', label: '100~150%', desc: '중위소득 확대 지원 구간' },
  { value: 'ABOVE_150', label: '150% 초과', desc: '소득 무관·금융 지원 위주' },
  { value: null, label: '잘 모르겠어요', desc: '확인 필요로 두고 계속 진행해요' },
]
const homelessOptions = [
  { value: true, label: '무주택이에요', desc: '본인 명의 주택이 없어요' },
  { value: false, label: '주택을 소유하고 있어요', desc: '자가 또는 분양권 보유' },
  { value: null, label: '확인 필요', desc: '나중에 공고 원문에서 확인할게요' },
]
const quickRegions = [
  { sido: '서울특별시', sigungu: '관악구', label: '서울 관악구' },
  { sido: '서울특별시', sigungu: '마포구', label: '서울 마포구' },
  { sido: '서울특별시', sigungu: '강남구', label: '서울 강남구' },
  { sido: '경기도', sigungu: '성남시', label: '경기 성남시' },
  { sido: '', sigungu: '', label: '전국 전체' },
]

const totalSteps = 5
const step = ref(0)
const showAll = ref(false)
const transitionName = ref('q-up')
const touchedHomeless = ref(values.value.isHomeless !== null && values.value.isHomeless !== undefined)
let autoTimer = null
onScopeDispose(()=>clearTimeout(autoTimer))
function advance() {
  const known = props.skipRegion && values.value.regionSido
  goStep(step.value === 1 && known ? 3 : step.value+1)
}

watch(
  step,
  (s) => {
    emit('readyChange', s === totalSteps - 1)
    emit('stepChange', s + 1)
  },
  { immediate: true },
)

const navigation = ref(null)
function focusQuestion(card) {
  const title = card.querySelector('.conv-question')
  title.tabIndex = -1
  title.focus({ preventScroll: true })
  if (navigation.value.getBoundingClientRect().top < 76 ||
      card.getBoundingClientRect().bottom > window.innerHeight) {
    navigation.value.scrollIntoView({ block: 'start', behavior: 'instant' })
  }
}

function goStep(nextIndex) {
  clearTimeout(autoTimer)
  const clamped = Math.max(0, Math.min(totalSteps - 1, nextIndex))
  transitionName.value = clamped >= step.value ? 'q-up' : 'q-down'
  step.value = clamped
}

function autoNext() {
  clearTimeout(autoTimer)
  autoTimer = setTimeout(() => {
    if (step.value < totalSteps - 1) {
      advance()
    } else {
      emit('complete')
    }
  }, 240)
}

function selectAge(val) {
  values.value.ageBand = val
  autoNext()
}

function selectHousehold(val) {
  values.value.householdType = val
  if (val === 'YOUTH_SINGLE' || val === 'SINGLE') {
    values.value.householdSize = 1
    autoNext()
  } else if (!values.value.householdSize || values.value.householdSize < 2) {
    values.value.householdSize = 2
  }
}

const sigunguOptions = computed(() => sigunguOptionsFor(values.value.regionSido))

function handleSidoChange(nextSido) {
  values.value.regionSido = nextSido || ''
  const valid = sigunguOptionsFor(values.value.regionSido).some(
    (opt) => opt.value === values.value.regionSigungu,
  )
  if (!valid) values.value.regionSigungu = ''
}

function selectQuickRegion(item) {
  values.value.regionSido = item.sido
  values.value.regionSigungu = item.sigungu
  autoNext()
}

function selectIncome(val) {
  values.value.incomeBand = val
  autoNext()
}

function selectHomeless(val) {
  touchedHomeless.value = true
  values.value.isHomeless = val
  autoNext()
}

function resetAll() {
  clearTimeout(autoTimer)
  values.value.ageBand = null
  values.value.householdType = null
  values.value.householdSize = null
  if (!props.skipRegion) {
    values.value.regionSido = ''
    values.value.regionSigungu = ''
  }
  values.value.incomeBand = null
  values.value.isHomeless = null
  touchedHomeless.value = false
  goStep(0)
}

const summaryChips = computed(() => {
  const chips = []
  const age = ages.find((a) => a.value === values.value.ageBand)
  if (age) chips.push({ step: 0, text: age.label })
  const hh = households.find((h) => h.value === values.value.householdType)
  if (hh) {
    const size = values.value.householdSize ? ` · ${values.value.householdSize}인` : ''
    chips.push({ step: 1, text: `${hh.label}${size}` })
  }
  if (!props.skipRegion && (values.value.regionSido || values.value.regionSigungu)) {
    chips.push({
      step: 2,
      text: [values.value.regionSido, values.value.regionSigungu].filter(Boolean).join(' '),
    })
  }
  const inc = incomes.find((i) => i.value === values.value.incomeBand && i.value !== null)
  if (inc) chips.push({ step: 3, text: `중위소득 ${inc.label}` })
  if (values.value.isHomeless === true) chips.push({ step: 4, text: '무주택' })
  else if (values.value.isHomeless === false) chips.push({ step: 4, text: '주택 소유' })
  return chips
})
</script>

<template>
  <div v-if="props.conversational" class="conv-wrap">
    <div v-if="summaryChips.length" class="conv-chips">
      <button
        v-for="chip in summaryChips"
        :key="chip.step"
        type="button"
        class="conv-chip"
        :class="{ active: step === chip.step }"
        @click="goStep(chip.step)"
      >
        {{ chip.text }}
      </button>
      <button type="button" class="conv-reset-chip" @click="resetAll">초기화</button>
    </div>

    <div ref="navigation" class="conv-nav">
      <button v-if="step > 0" type="button" class="conv-text-btn"
        @click="goStep(step === 3 && props.skipRegion && values.regionSido ? 1 : step - 1)">
        ← 이전 질문
      </button>
    </div>
    <div class="conv-stage">
      <transition :name="transitionName" mode="out-in" @after-enter="focusQuestion">
        <!-- Step 0: 나이 구간 -->
        <section v-if="step === 0" key="step-0" class="conv-card">
          <h2 class="conv-question">연령대가 어떻게 되시나요?</h2>
          <div class="conv-options">
            <button
              v-for="item in ages"
              :key="item.value"
              type="button"
              class="conv-option"
              :class="{ selected: values.ageBand === item.value }"
              @click="selectAge(item.value)"
            >
              <div class="conv-option-text">
                <strong>{{ item.label }}</strong>
                <span>{{ item.desc }}</span>
              </div>
              <span class="conv-check" aria-hidden="true">
                <svg width="14" height="14" viewBox="0 0 16 16" fill="none">
                  <path
                    d="M3.5 8.5L6.5 11.5L12.5 4.5"
                    stroke="currentColor"
                    stroke-width="2.2"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                  />
                </svg>
              </span>
            </button>
          </div>
        </section>

        <!-- Step 1: 가구 형태 -->
        <section v-else-if="step === 1" key="step-1" class="conv-card">
          <h2 class="conv-question">어떤 가구 형태인가요?</h2>
          <div class="conv-options">
            <button
              v-for="item in households"
              :key="item.value"
              type="button"
              class="conv-option"
              :class="{ selected: values.householdType === item.value }"
              @click="selectHousehold(item.value)"
            >
              <div class="conv-option-text">
                <strong>{{ item.label }}</strong>
                <span>{{ item.desc }}</span>
              </div>
              <span class="conv-check" aria-hidden="true">
                <svg width="14" height="14" viewBox="0 0 16 16" fill="none">
                  <path
                    d="M3.5 8.5L6.5 11.5L12.5 4.5"
                    stroke="currentColor"
                    stroke-width="2.2"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                  />
                </svg>
              </span>
            </button>
          </div>
          <div
            v-if="
              values.householdType &&
              values.householdType !== 'YOUTH_SINGLE' &&
              values.householdType !== 'SINGLE'
            "
            class="conv-inline-extra"
          >
            <FormField
              v-model.number="values.householdSize"
              label="가구원 수 (명)"
              type="number"
              min="1"
              max="50"
            />
            <button type="button" class="button button-primary" @click="advance">다음</button>
          </div>
        </section>

        <!-- Step 2: 관심 지역 -->
        <section v-else-if="step === 2" key="step-2" class="conv-card">
          <h2 class="conv-question">어느 지역의 지원을 찾으시나요?</h2>
          <p class="muted conv-sub">전국 정책과 선택한 지역의 지자체 지원을 함께 찾아드려요.</p>
          <div class="conv-quick-chips">
            <button
              v-for="item in quickRegions"
              :key="item.label"
              type="button"
              class="conv-quick-chip"
              :class="{
                selected:
                  values.regionSido === item.sido && values.regionSigungu === item.sigungu,
              }"
              @click="selectQuickRegion(item)"
            >
              {{ item.label }}
            </button>
          </div>
          <div class="form-columns conv-region-inputs">
            <SelectField
              :model-value="values.regionSido || null"
              label="시·도"
              placeholder="전국 (전체)"
              :options="SIDO_OPTIONS"
              @update:model-value="handleSidoChange"
            />
            <SelectField
              v-model="values.regionSigungu"
              label="시·군·구"
              :placeholder="
                !values.regionSido
                  ? '시·도를 먼저 선택하세요'
                  : sigunguOptions.length
                    ? '전체 시·군·구'
                    : '단일 행정구역'
              "
              :options="sigunguOptions"
              :disabled="!values.regionSido || !sigunguOptions.length"
            />
          </div>
          <div class="conv-inline-next">
            <button type="button" class="button button-primary conv-full-btn" @click="goStep(3)">
              {{
                values.regionSido || values.regionSigungu
                  ? `${[values.regionSido, values.regionSigungu].filter(Boolean).join(' ')}으로 다음`
                  : '전국 기준으로 다음'
              }}
            </button>
          </div>
        </section>

        <!-- Step 3: 소득 구간 -->
        <section v-else-if="step === 3" key="step-3" class="conv-card">
          <h2 class="conv-question">기준 중위소득 구간을 알고 계신가요?</h2>
          <p class="muted conv-sub">정확한 소득 금액은 입력하지 않아도 괜찮아요.</p>
          <div class="conv-options">
            <button
              v-for="item in incomes"
              :key="String(item.value)"
              type="button"
              class="conv-option"
              :class="{ selected: values.incomeBand === item.value }"
              @click="selectIncome(item.value)"
            >
              <div class="conv-option-text">
                <strong>{{ item.label }}</strong>
                <span>{{ item.desc }}</span>
              </div>
              <span class="conv-check" aria-hidden="true">
                <svg width="14" height="14" viewBox="0 0 16 16" fill="none">
                  <path
                    d="M3.5 8.5L6.5 11.5L12.5 4.5"
                    stroke="currentColor"
                    stroke-width="2.2"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                  />
                </svg>
              </span>
            </button>
          </div>
          <div class="conv-slot">
            <slot />
          </div>
        </section>

        <!-- Step 4: 무주택 여부 -->
        <section v-else key="step-4" class="conv-card">
          <h2 class="conv-question">현재 무주택 상태이신가요?</h2>
          <p class="muted conv-sub">마지막 질문이에요. 선택하면 맞춤 지원을 바로 확인할 수 있어요.</p>
          <div class="conv-options">
            <button
              v-for="item in homelessOptions"
              :key="String(item.value)"
              type="button"
              class="conv-option"
              :class="{
                selected:
                  values.isHomeless === item.value &&
                  (item.value !== null || touchedHomeless),
              }"
              @click="selectHomeless(item.value)"
            >
              <div class="conv-option-text">
                <strong>{{ item.label }}</strong>
                <span>{{ item.desc }}</span>
              </div>
              <span class="conv-check" aria-hidden="true">
                <svg width="14" height="14" viewBox="0 0 16 16" fill="none">
                  <path
                    d="M3.5 8.5L6.5 11.5L12.5 4.5"
                    stroke="currentColor"
                    stroke-width="2.2"
                    stroke-linecap="round"
                    stroke-linejoin="round"
                  />
                </svg>
              </span>
            </button>
          </div>
        </section>
      </transition>
    </div>


  </div>

  <div v-else class="stack">
    <div v-if="props.conversational" class="conv-meta">
      <span class="muted housing-caption">모든 조건을 한 번에 보고 수정할 수 있어요.</span>
      <button type="button" class="conv-mode-toggle" @click="showAll = false">
        단계별 질문으로 보기
      </button>
    </div>
    <div class="form-columns housing-profile-grid">
      <section class="panel stack">
        <h2>나이와 가구</h2>
        <SelectField v-model="values.ageBand" label="나이 구간" :options="ages" /><SelectField
          v-model="values.householdType"
          label="가구 형태"
          :options="households"
        /><FormField
          v-model.number="values.householdSize"
          label="가구원 수"
          type="number"
          min="1"
          max="50"
        />
      </section>
      <section class="panel stack">
        <h2>관심 지역</h2>
        <SelectField
          :model-value="values.regionSido || null"
          label="시·도"
          placeholder="전국 (전체)"
          :options="SIDO_OPTIONS"
          @update:model-value="handleSidoChange"
        /><SelectField
          v-model="values.regionSigungu"
          label="시·군·구"
          :placeholder="
            !values.regionSido
              ? '시·도를 먼저 선택하세요'
              : sigunguOptions.length
                ? '전체 시·군·구'
                : '단일 행정구역'
          "
          :options="sigunguOptions"
          :disabled="!values.regionSido || !sigunguOptions.length"
        />
        <p class="muted housing-caption">전국 정책과 선택한 지역의 지원을 함께 살펴봐요.</p>
      </section>
      <section class="panel stack">
        <h2>소득 구간</h2>
        <div class="housing-choice-grid">
          <button
            v-for="item in incomes"
            :key="String(item.value)"
            type="button"
            :aria-pressed="values.incomeBand === item.value"
            class="button"
            :class="values.incomeBand === item.value ? 'button-secondary' : 'button-outline'"
            @click="values.incomeBand = item.value"
          >
            {{ item.label }}
          </button>
        </div>
        <p class="muted housing-caption">정확한 소득 금액은 입력하지 않아요.</p>
      </section>
      <section class="panel stack">
        <h2>주거 조건</h2>
        <SelectField
          v-model="values.isHomeless"
          label="무주택 여부"
          :options="[
            { value: true, label: '무주택이에요' },
            { value: false, label: '주택을 소유하고 있어요' },
          ]"
          placeholder="확인 필요"
        /><slot />
      </section>
    </div>
  </div>
</template>

<style scoped>
.conv-wrap {
  display: grid;
  gap: 20px;
}
.conv-top {
  display: grid;
  gap: 10px;
}
.conv-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.conv-count {
  font-size: 13px;
  font-weight: 700;
  color: var(--primary-text);
  font-variant-numeric: tabular-nums;
}
.conv-mode-toggle {
  border: 0;
  background: transparent;
  padding: 4px 8px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--muted);
}
.conv-mode-toggle:hover {
  background: var(--background);
  color: var(--text);
}
.conv-progress {
  height: 5px;
  border-radius: 999px;
  background: #e9eef8;
  overflow: hidden;
}
.conv-progress > span {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: var(--primary);
  transition: width 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}
.conv-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}
.conv-chip {
  border: 1px solid #dbe4f7;
  background: var(--primary-soft);
  color: var(--primary-text);
  border-radius: 999px;
  padding: 4px 11px;
  font-size: 12.5px;
  font-weight: 600;
  transition:
    background-color 0.15s ease,
    border-color 0.15s ease;
}
.conv-chip.active,
.conv-chip:hover {
  border-color: var(--primary);
  background: #e4ecff;
}
.conv-reset-chip {
  border: 1px solid var(--border);
  background: var(--surface);
  color: var(--muted);
  border-radius: 999px;
  padding: 4px 10px;
  font-size: 12px;
  font-weight: 600;
}
.conv-reset-chip:hover {
  color: var(--text);
  border-color: #c5cedb;
}
.conv-stage {
  min-height: 310px;
}
.conv-card {
  display: grid;
  gap: 12px;
  padding: 12px 0 8px;
}
.conv-question {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.38;
  letter-spacing: -0.03em;
}
.conv-sub {
  font-size: 14.5px;
  margin-top: -4px;
}
.conv-options {
  display: grid;
  gap: 8px;
  margin-top: 10px;
}
.conv-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  width: 100%;
  padding: 12px 16px;
  border: 1.5px solid transparent;
  border-radius: 16px;
  background: #f7f9fc;
  text-align: left;
  transition:
    border-color 0.16s ease,
    background-color 0.16s ease,
    transform 0.14s ease;
}
.conv-option-text {
  display: grid;
  gap: 3px;
}
.conv-option strong {
  font-size: 16px;
  font-weight: 700;
  color: var(--text);
}
.conv-option-text span {
  font-size: 13.5px;
  color: var(--muted);
}
.conv-check {
  flex: none;
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: 50%;
  background: #e5ebf5;
  color: #9aa7bc;
  transition:
    background-color 0.16s ease,
    color 0.16s ease,
    transform 0.18s cubic-bezier(0.34, 1.56, 0.64, 1);
}
.conv-option:hover {
  background: #eff4fc;
}
.conv-option:active {
  transform: scale(0.985);
}
.conv-option.selected {
  border-color: var(--primary);
  background: var(--primary-soft);
}
.conv-option.selected strong {
  color: var(--primary-text);
}
.conv-option.selected .conv-check {
  background: var(--primary);
  color: #ffffff;
  transform: scale(1.06);
}
.conv-quick-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 4px;
}
.conv-quick-chip {
  padding: 9px 14px;
  border: 1.5px solid var(--border);
  border-radius: 999px;
  background: var(--surface);
  font-size: 14px;
  font-weight: 600;
  color: var(--text);
  transition:
    border-color 0.15s ease,
    background-color 0.15s ease;
}
.conv-quick-chip:hover {
  border-color: #b4c6f5;
  background: #fafcff;
}
.conv-quick-chip.selected {
  border-color: var(--primary);
  background: var(--primary-soft);
  color: var(--primary-text);
}
.conv-region-inputs {
  margin-top: 8px;
}
.conv-inline-extra {
  display: flex;
  align-items: flex-end;
  gap: 12px;
  margin-top: 6px;
}
.conv-inline-extra > :first-child {
  flex: 1;
}
.conv-inline-next {
  margin-top: 10px;
}
.conv-full-btn {
  width: 100%;
}
.conv-slot {
  margin-top: 6px;
}
.conv-nav {
  scroll-margin-top: 84px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.conv-text-btn {
  border: 0;
  background: transparent;
  padding: 8px 0;
  min-height: 44px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 600;
  color: var(--muted);
}
.conv-text-btn:hover:not(:disabled) {
  background: var(--background);
  color: var(--text);
}

/* 토스 스타일 아래→위 슬라이드 전환 */
.q-up-enter-active,
.q-up-leave-active,
.q-down-enter-active,
.q-down-leave-active {
  transition:
    opacity 0.22s ease,
    transform 0.24s cubic-bezier(0.22, 1, 0.36, 1);
}
.q-up-enter-from {
  opacity: 0;
  transform: translateY(18px);
}
.q-up-leave-to {
  opacity: 0;
  transform: translateY(-14px);
}
.q-down-enter-from {
  opacity: 0;
  transform: translateY(-18px);
}
.q-down-leave-to {
  opacity: 0;
  transform: translateY(14px);
}

@media (max-width: 720px) {
  .conv-card {
    padding: 20px;
  }
  .conv-option {
    flex-direction: column;
    align-items: flex-start;
    gap: 3px;
  }
}
@media (prefers-reduced-motion: reduce) {
  .q-up-enter-active,
  .q-up-leave-active,
  .q-down-enter-active,
  .q-down-leave-active,
  .conv-progress > span {
    transition: none !important;
  }
}
</style>
