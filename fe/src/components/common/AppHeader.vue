<script setup>
import { RouterLink, useRoute } from 'vue-router'
import brandSymbol from '../../assets/brand-symbol.png'
import { useAuthStore } from '../../stores/auth.js'
import UserAvatar from './UserAvatar.vue'

defineProps({ authLayout: Boolean })
const auth = useAuthStore()
const route = useRoute()
</script>

<template>
  <header class="app-header">
    <div class="header-inner">
      <RouterLink class="brand" :to="{ name: 'home' }">
        <img :src="brandSymbol" alt="" width="28" height="28" />
        주거안심 AI 비서
      </RouterLink>
      <RouterLink v-if="authLayout" class="account-link" :to="{ name: 'home' }"
        >둘러보기</RouterLink
      >
      <template v-else>
        <nav class="site-nav" aria-label="주 메뉴">
          <RouterLink :to="{ name: 'home' }">홈</RouterLink>
          <RouterLink
            :class="{ 'area-active': route.meta.area === 'leases' }"
            :to="{ name: 'leases' }"
            >내 계약</RouterLink
          >
          <RouterLink
            :class="{ 'area-active': route.meta.area === 'refunds' }"
            :to="{ name: 'refunds' }"
            >반환 상담</RouterLink
          >
          <RouterLink
            :class="{ 'area-active': route.meta.area === 'reminders' }"
            :to="{ name: 'reminders' }"
            >알림</RouterLink
          >
        </nav>
        <RouterLink v-if="auth.user" class="account-link profile-link" :to="{ name: 'profile' }">
          <UserAvatar :name="auth.user.nickname" :src="auth.user.profileImageUrl" />
          <span>{{ auth.user.nickname }}<small>내 프로필</small></span>
        </RouterLink>
        <RouterLink v-else class="account-link" :to="{ name: 'login' }">로그인</RouterLink>
      </template>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  border-bottom: 1px solid var(--border);
}
.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  width: min(calc(100% - 32px), 1120px);
  min-height: 79px;
  margin-inline: auto;
}
.brand,
.account-link,
.site-nav a {
  display: inline-flex;
  align-items: center;
  min-height: 44px;
  color: var(--text);
  text-decoration: none;
}
.brand {
  flex: none;
  gap: 10px;
  font-size: 17px;
  font-weight: 700;
}
.profile-link {
  gap: 8px;
  min-width: 0;
}
.profile-link > span:last-child {
  min-width: 0;
  overflow-wrap: anywhere;
}
.profile-link small {
  display: block;
  color: var(--muted);
  font-size: 12px;
}
.site-nav {
  display: flex;
  gap: clamp(24px, 5vw, 88px);
}
.site-nav a {
  color: var(--muted);
}
.router-link-exact-active:not(.brand),
.site-nav .area-active {
  color: var(--primary-text);
  font-weight: 700;
}

@media (max-width: 720px) {
  .header-inner {
    min-height: 63px;
    gap: 12px;
  }
  .brand {
    font-size: 15px;
    gap: 6px;
  }
  .site-nav {
    display: none;
  }
}
</style>
