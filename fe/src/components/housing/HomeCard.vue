<script setup>
import { cleanAddress, homeName } from '../../utils/homeDisplay.js'
import { manwon } from '../../utils/housing.js'
defineProps({ card: { type: Object, required: true } })
</script>
<template>
  <RouterLink
    class="home-card panel"
    :to="{ name: 'home-detail', params: { homeCardId: card.homeCardId } }"
    ><span class="home-card-kind">{{
      {
        APARTMENT: '아파트',
        OFFICETEL: '오피스텔',
        MULTI_FAMILY: '연립·다세대',
        SINGLE_FAMILY: '단독·다가구',
      }[card.propertyType]
    }}</span>
    <h2>{{ homeName(card) }}</h2>
    <p v-if="homeName(card) !== cleanAddress(card.addressText)" class="muted">
      {{ cleanAddress(card.addressText) }}
    </p>
    <strong
      >{{ card.leaseType === 'JEONSE' ? '전세' : '보증금' }}
      {{ manwon(card.depositManwon) }}</strong
    >
    <p>
      월세 {{ manwon(card.monthlyRentManwon) }} · 관리비 {{ manwon(card.maintenanceFeeManwon) }}
    </p>
    <span class="home-card-link"
      >거래와 월 부담 확인 <span aria-hidden="true">→</span></span
    ></RouterLink
  >
</template>
<style scoped>
.home-card {
  display: grid;
  gap: 12px;
  color: var(--text);
  text-decoration: none;
  transition:
    border-color 0.15s,
    transform 0.15s;
}
.home-card:hover {
  border-color: var(--primary);
  transform: translateY(-2px);
}
.home-card-kind,
.home-card-link {
  color: var(--primary-text);
  font-size: 14px;
}
.home-card-link {
  margin-top: 10px;
  font-weight: 700;
}
.home-card strong {
  font-size: 22px;
}
.home-card h2 {
  font-size: 20px;
}
</style>
