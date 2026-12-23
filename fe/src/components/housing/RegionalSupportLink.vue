<script setup>
import { computed } from 'vue'
import { homeRegion } from '../../utils/homeRegion.js'

const props = defineProps({ address: { type: String, default: '' } })
const region = computed(() => homeRegion(props.address))
</script>

<template>
  <RouterLink class="regional-support" :to="{ name: region ? 'policies' : 'support-profile' }">
    <svg
      width="20"
      height="20"
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="1.8"
      aria-hidden="true"
    >
      <path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 1 1 16 0Z" />
      <circle cx="12" cy="10" r="3" />
    </svg>
    <span>{{
      region
        ? [region.regionSido, region.regionSigungu].filter(Boolean).join(' ') + ' 지원 정책 보기'
        : '주거 지원 알아보기'
    }}</span>
    <svg
      width="18"
      height="18"
      viewBox="0 0 20 20"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      aria-hidden="true"
    >
      <path d="m7 4 6 6-6 6" />
    </svg>
  </RouterLink>
</template>

<style scoped>
.regional-support {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 48px;
  padding: 10px 14px;
  border-radius: 12px;
  background: var(--primary-soft, #f3f6ff);
  color: var(--primary-text);
  font-size: 15px;
  font-weight: 650;
  text-decoration: none;
  word-break: keep-all;
}
.regional-support svg {
  flex: none;
}
.regional-support svg:last-child {
  margin-left: auto;
}
.regional-support:hover {
  background: #e7edff;
}
</style>
