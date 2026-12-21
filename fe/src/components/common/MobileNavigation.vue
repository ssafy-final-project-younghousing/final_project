<script setup>
import { RouterLink, useRoute } from 'vue-router'
import map from '../../assets/housing/nav-map.png'
import support from '../../assets/housing/nav-support.png'
import home from '../../assets/nav-home.svg'
import activeHome from '../../assets/nav-home-active.svg'
import leases from '../../assets/nav-leases.svg'
import activeLeases from '../../assets/nav-leases-active.svg'
import refunds from '../../assets/nav-refunds.svg'
import activeRefunds from '../../assets/nav-refunds-active.svg'
import reminders from '../../assets/nav-reminders.svg'
import activeReminders from '../../assets/nav-reminders-active.svg'

const route = useRoute()
const items = [
  { name: 'home', label: '홈', icon: home, activeIcon: activeHome },
  { name: 'homes', label: '집 찾기', icon: map, activeIcon: map },
  {
    name: 'support-profile',
    area: 'support',
    label: '주거 지원',
    icon: support,
    activeIcon: support,
  },
  { name: 'leases', label: '내 계약', icon: leases, activeIcon: activeLeases },
  { name: 'refunds', label: '반환 상담', icon: refunds, activeIcon: activeRefunds },
  { name: 'reminders', label: '알림', icon: reminders, activeIcon: activeReminders },
]
</script>

<template>
  <nav class="mobile-nav" aria-label="모바일 주 메뉴">
    <RouterLink
      v-for="item in items"
      :key="item.name"
      :to="{ name: item.name }"
      :class="{ active: (route.meta.area || route.name) === (item.area || item.name) }"
    >
      <img
        :src="
          (route.meta.area || route.name) === (item.area || item.name) ? item.activeIcon : item.icon
        "
        alt=""
      />
      {{ item.label }}
    </RouterLink>
  </nav>
</template>

<style scoped>
.mobile-nav {
  display: none;
}
@media (max-width: 720px) {
  .mobile-nav {
    position: fixed;
    z-index: 20;
    inset: auto 0 0;
    display: flex;
    min-height: 72px;
    padding-bottom: env(safe-area-inset-bottom, 0);
    border-top: 1px solid var(--border);
    background: var(--surface);
  }
  .mobile-nav a {
    display: flex;
    flex: 1;
    flex-direction: column;
    gap: 4px;
    align-items: center;
    justify-content: center;
    color: var(--muted);
    font-size: 12px;
    text-decoration: none;
  }
  .mobile-nav a.active {
    color: var(--primary-text);
    font-weight: 700;
  }
}
</style>

<style scoped>
.mobile-nav img {
  width: 22px;
  height: 22px;
  object-fit: contain;
}
.mobile-nav a.active img {
  background: var(--primary-soft);
  border-radius: 7px;
}
</style>
