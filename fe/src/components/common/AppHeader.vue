<script setup>
import { RouterLink, useRoute } from 'vue-router'
import { useAuthStore } from '../../stores/auth.js'
import SkeletonBlock from './SkeletonBlock.vue'
import UserAvatar from './UserAvatar.vue'

defineProps({ authLayout: Boolean })
const auth = useAuthStore()
import { useHousingStore } from '../../stores/housing.js'
const housing = useHousingStore()
const emit = defineEmits(['start-support'])
const route = useRoute()
</script>

<template>
  <header class="app-header">
    <div class="header-inner">
      <RouterLink class="brand" :to="{ name: 'home' }">
        <img src="/house-key.svg" alt="" width="28" height="28" />
        주거안심 AI 비서
      </RouterLink>
      <RouterLink v-if="authLayout" class="account-link" :to="{ name: 'home' }"
        >둘러보기</RouterLink
      >
      <template v-else>
        <nav class="site-nav" aria-label="주 메뉴">
          <RouterLink :class="{ 'area-active': route.name === 'home' }" :to="{ name: 'home' }"
            >홈</RouterLink
          >
          <RouterLink
            :class="{ 'area-active': route.meta.area === 'homes' }"
            :to="
              route.meta.area === 'support' && housing.supportHome
                ? housing.supportHome.from
                : { name: 'homes' }
            "
            >집 찾기</RouterLink
          >
          <RouterLink
            :class="{ 'area-active': route.meta.area === 'support' }"
            @click="emit('start-support')"
            :to="{ name: 'support-profile' }"
            >주거 지원</RouterLink
          >
          <RouterLink
            :class="{ 'area-active': route.meta.area === 'refunds' }"
            :to="{ name: 'refunds' }"
            >반환 상담</RouterLink
          >
        </nav>
        <span
          v-if="auth.status === 'unknown'"
          class="account-link profile-link"
          aria-hidden="true"
          inert
          ><SkeletonBlock width="32px" height="32px" circle /><SkeletonBlock width="64px"
        /></span>
        <RouterLink
          v-else-if="auth.user"
          class="account-link profile-link"
          :to="{ name: 'profile' }"
        >
          <UserAvatar :user-id="auth.user.userId" :name="auth.user.nickname" :src="auth.user.profileImageUrl" />
          <span class="profile-copy"
            ><span class="profile-name">{{ auth.user.nickname }}</span
            ><small>내 프로필</small></span
          >
        </RouterLink>
        <RouterLink v-else class="account-link" :to="{ name: 'login' }">로그인</RouterLink>
      </template>
    </div>
  </header>
</template>

<style scoped>
.app-header {
  position: sticky;
  top: 0;
  z-index: 50;
  background: rgba(255, 255, 255, 0.94);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid var(--border);
  box-shadow: 0 2px 12px rgba(15, 23, 42, 0.05);
}
.header-inner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  width: min(calc(100% - 32px), 1120px);
  height: 60px;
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
  gap: 9px;
  font-size: 16px;
  font-weight: 700;
  letter-spacing: -0.02em;
}
.brand img {
  width: 28px;
  height: 28px;
  border-radius: 7px;
  object-fit: contain;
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
  align-items: stretch;
  height: 100%;
  gap: clamp(18px, 2.5vw, 36px);
}
.site-nav a {
  position: relative;
  height: 100%;
  padding-inline: 4px;
  color: var(--muted);
  font-size: 15px;
  white-space: nowrap;
  transition: color 0.15s ease;
}
.site-nav a:hover {
  color: var(--text);
}
.router-link-exact-active:not(.brand),
.site-nav .area-active {
  color: var(--primary-text);
  font-weight: 700;
}

@media (max-width: 720px) {
  .header-inner {
    height: 64px;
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

<style scoped>
.site-nav .area-active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 2.5px;
  border-radius: 2px 2px 0 0;
  background: var(--primary);
}
@media (min-width: 721px) and (max-width: 1000px) {
  .brand {
    font-size: 14px;
  }
  .site-nav {
    gap: 16px;
  }
  .header-inner {
    gap: 16px;
  }
}
</style>

<style scoped>
@media (max-width: 720px) {
  .profile-link > :first-child {
    display: none;
  }
  .profile-link .profile-name {
    display: none;
  }
  .profile-link {
    flex: none;
    gap: 0;
  }
  .profile-link small {
    font-size: 13px;
    color: var(--text);
    white-space: nowrap;
  }
  .profile-link.router-link-exact-active small {
    color: var(--primary-text);
  }
}
</style>
