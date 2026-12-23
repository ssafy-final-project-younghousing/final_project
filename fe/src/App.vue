<script setup>
import { failedPage } from './router/recovery.js'
import { ref, watch, onScopeDispose } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import LoadingSkeleton from './components/common/LoadingSkeleton.vue'
import AppHeader from './components/common/AppHeader.vue'
import MobileNavigation from './components/common/MobileNavigation.vue'
import { useHousingStore } from './stores/housing.js'
import { useAuthStore } from './stores/auth.js'

const auth = useAuthStore()

const route = useRoute()
const supportStart = ref(0)
function startSupport() {
  useHousingStore().leaveSupport('')
  if (route.name === 'support-profile') {
    supportStart.value++
    window.scrollTo(0, 0)
  }
}
const content = ref(null)
const router = useRouter()
const navigating = ref(true)
const pendingPath = ref(window.location.pathname)
let loadingTimer
function finishNavigation() {
  clearTimeout(loadingTimer)
  navigating.value = false
}
const stopBefore = router.beforeEach((to) => {
  pendingPath.value = to.path
  clearTimeout(loadingTimer)
  loadingTimer = setTimeout(() => {
    navigating.value = true
  }, 120)
})
const stopAfter = router.afterEach((to, from, failure) => {
  finishNavigation()
  if (!failure && from.meta.area === 'support' && to.meta.area !== 'support')
    useHousingStore().leaveSupport(to.fullPath)
})
const stopError = router.onError(finishNavigation)
void router.isReady().then(finishNavigation, finishNavigation)
onScopeDispose(() => {
  clearTimeout(loadingTimer)
  stopBefore()
  stopAfter()
  stopError()
})
function routeSkeleton(path) {
  if (path === '/homes/new') return 'explorer'
  if (path === '/refunds') return 'refund-select'
  if (path.endsWith('/consultations/new')) return 'consultation-start'
  if (/^\/homes$|^\/profile\/homes$/.test(path)) return 'homes'
  if (/^\/leases$/.test(path)) return 'leases'
  if (/^\/(support\/)?(policies|notices)$/.test(path)) return 'policies'
  if (/chat|consult/.test(path)) return 'chat'
  if (/new|edit|profile|renew|login/.test(path)) return 'form'
  return 'detail'
}
watch(
  () => route.path,
  () => content.value?.focus({ preventScroll: true }),
  { flush: 'post' },
)
</script>

<template>
  <a class="skip-link" href="#main-content">본문으로 건너뛰기</a>
  <AppHeader @start-support="startSupport" :auth-layout="Boolean(route.meta.authLayout)" />

  <main
    id="main-content"
    ref="content"
    tabindex="-1"
    :class="{
      'f34-area':
        ['leases', 'refunds', 'profile'].includes(route.meta.area) ||
        ['profile', 'logout'].includes(route.name),
    }"
  >
    <section v-if="failedPage" class="page page-form stack" role="alert">
      <h1>페이지를 불러오지 못했어요</h1>
      <p>인터넷 연결을 확인하고 다시 시도해 주세요.</p>
      <a class="button button-primary" :href="failedPage">다시 시도</a>
      <a href="/">홈으로 돌아가기</a>
    </section>
    <section v-else-if="navigating" class="page page-wide">
      <LoadingSkeleton :layout="routeSkeleton(pendingPath)" label="화면을 준비하고 있어요." />
    </section>
    <RouterView
      v-else
      :key="
        route.name === 'support-profile'
          ? auth.sessionVersion + '-survey-' + supportStart
          : auth.sessionVersion
      "
    />
  </main>
  <MobileNavigation
    @start-support="startSupport"
    v-if="route.name && !route.meta.authLayout && route.name !== 'consultation-chat'"
  />
</template>

<style>
@media (prefers-reduced-motion: no-preference) {
  #main-content > .page {
    animation: page-arrival 260ms cubic-bezier(0.2, 0.7, 0.2, 1);
  }
  @keyframes page-arrival {
    from {
      opacity: 0.45;
      translate: 0 8px;
    }
  }
  .housing-page .button:not(:disabled) {
    transition:
      transform 160ms ease,
      background-color 180ms ease,
      box-shadow 180ms ease;
  }
  @media (hover: hover) {
    .housing-page .button-primary:hover {
      transform: translateY(-2px);
      box-shadow: 0 6px 14px #3052df26;
    }
  }
  .housing-page .button:active:not(:disabled) {
    transform: scale(0.98);
  }
}
</style>
