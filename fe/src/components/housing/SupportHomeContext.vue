<script setup>
import { homeName } from '../../utils/homeDisplay.js'
import { computed } from 'vue'
import { useHousingStore } from '../../stores/housing.js'
import { formatHousingAmount as manwon } from '../../utils/housing.js'
const store = useHousingStore()
const link = computed(() => store.supportHome)
const summary = computed(() => {
  const h = link.value.home
  return [
    h.leaseType === 'JEONSE' ? '전세' : '월세',
    h.areaM2 && h.areaM2 + '㎡',
    h.depositManwon !== '' && h.depositManwon != null && '보증금 ' + manwon(h.depositManwon),
    h.leaseType === 'MONTHLY_RENT' &&
      h.monthlyRentManwon !== '' &&
      h.monthlyRentManwon != null &&
      '월 ' + manwon(h.monthlyRentManwon),
  ]
    .filter(Boolean)
    .join(' · ')
})
</script>
<template>
  <RouterLink v-if="link" class="home-return" :to="link.from"
    >←
    {{
      link.draft?.step === 2
        ? '조건 입력 계속하기'
        : link.from.includes('expenses')
          ? '월 부담 계산으로'
          : '보던 집으로'
    }}</RouterLink
  >
  <slot />
  <aside v-if="link" class="home-context" aria-label="집 찾기에서 선택한 집">
    <div>
      <small
        >집 찾기 ·
        {{ [link.region.regionSido, link.region.regionSigungu].filter(Boolean).join(' ') }}</small
      >
      <strong>{{ homeName(link.home) }}</strong>
      <span>{{ summary }}</span>
    </div>
  </aside>
</template>
<style scoped>
.home-context {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 10px 20px;
  padding: 16px 20px;
  margin: 0 0 20px;
  background: var(--primary-soft, #f3f6ff);
  border-radius: 16px;
  word-break: keep-all;
  overflow-wrap: anywhere;
}
.home-context div {
  display: grid;
  gap: 4px;
}
.home-context small,
.home-return {
  font-size: 14px;
  color: var(--primary-text);
  font-weight: 650;
}
.home-return {
  display: inline-flex;
  align-items: center;
  align-self: flex-start;
  min-height: 44px;
  width: fit-content;
  margin-bottom: 8px;
  text-decoration: none;
}
.home-return:hover {
  text-decoration: underline;
}
.home-context span {
  font-size: 14px;
  color: var(--muted);
}
</style>
