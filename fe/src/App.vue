<script setup>
import { defineAsyncComponent, ref, watch } from 'vue'
import { RouterView, useRoute } from 'vue-router'
import AppHeader from './components/common/AppHeader.vue'
import MobileNavigation from './components/common/MobileNavigation.vue'
import { useAuthStore } from './stores/auth.js'

const auth = useAuthStore()

const DeveloperTools = import.meta.env.DEV
  ? defineAsyncComponent(() => import('./dev/DeveloperTools.vue'))
  : null
const route = useRoute()
const content = ref(null)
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
    <RouterView :key="auth.sessionVersion" />
  </main>
  <MobileNavigation
    v-if="route.name && !route.meta.authLayout && route.name !== 'consultation-chat'"
  />
</template>
