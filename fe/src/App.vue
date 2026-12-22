<script setup>
import { defineAsyncComponent, ref, watch, onScopeDispose } from 'vue'
import { RouterView, useRoute, useRouter } from 'vue-router'
import LoadingSkeleton from './components/common/LoadingSkeleton.vue'
import AppHeader from './components/common/AppHeader.vue'
import MobileNavigation from './components/common/MobileNavigation.vue'
import { useAuthStore } from './stores/auth.js'

const auth = useAuthStore()

const DeveloperTools = import.meta.env.DEV
  ? defineAsyncComponent(() => import('./dev/DeveloperTools.vue'))
  : null
const route = useRoute()
const content = ref(null)
const router = useRouter()
const navigating = ref(true)
const pendingPath = ref(window.location.pathname)
const stopBefore = router.beforeEach((to) => { pendingPath.value = to.path; navigating.value = true })
const stopAfter = router.afterEach(() => { navigating.value = false })
const stopError = router.onError(() => { navigating.value = false })
void router.isReady().then(() => { navigating.value = false }).catch(() => { navigating.value = false })
onScopeDispose(() => { stopBefore(); stopAfter(); stopError() })
function routeSkeleton(path) {
  if (/^\/homes$|^\/profile\/homes$/.test(path)) return 'homes'
  if (/^\/leases$/.test(path)) return 'leases'
  if (/^\/(policies|notices)$/.test(path)) return 'policies'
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
  <AppHeader :auth-layout="Boolean(route.meta.authLayout)" />
  <component :is="DeveloperTools" v-if="DeveloperTools" />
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
    <section v-if="navigating" class="page page-wide"><LoadingSkeleton :layout="routeSkeleton(pendingPath)" label="화면을 준비하고 있어요." /></section>
    <RouterView v-else :key="auth.sessionVersion" />
  </main>
  <MobileNavigation
    v-if="route.name && !route.meta.authLayout && route.name !== 'consultation-chat'"
  />
</template>
