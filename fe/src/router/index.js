import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/login',
      name: 'login',
      meta: { authLayout: true },
      component: () => import('../views/auth/LoginView.vue'),
    },
    {
      path: '/auth/kakao/callback',
      name: 'kakao-callback',
      meta: { authLayout: true },
      component: () => import('../views/auth/KakaoCallbackView.vue'),
    },
    {
      path: '/profile',
      name: 'profile',
      meta: { requiresAuth: true },
      component: () => import('../views/auth/ProfileView.vue'),
    },
    {
      path: '/profile/logout',
      name: 'logout',
      meta: { requiresAuth: true },
      component: () => import('../views/auth/LogoutConfirmView.vue'),
    },
    {
      path: '/leases',
      name: 'leases',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseListView.vue'),
    },
    {
      path: '/homes/:homeCardId/leases',
      name: 'home-leases',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseListView.vue'),
    },
    {
      path: '/leases/new',
      name: 'lease-new',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseFormView.vue'),
    },
    {
      path: '/leases/:leaseId',
      name: 'lease-detail',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseDetailView.vue'),
    },
    {
      path: '/leases/:leaseId/edit',
      name: 'lease-edit',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseFormView.vue'),
    },
    {
      path: '/leases/:leaseId/renew',
      name: 'lease-renew',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseRenewView.vue'),
    },
    {
      path: '/reminders',
      name: 'reminders',
      meta: { requiresAuth: true, area: 'reminders' },
      component: () => import('../views/leases/RemindersView.vue'),
    },
    {
      path: '/leases/:leaseId/checks',
      name: 'lease-checks',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseChecksView.vue'),
    },
    {
      path: '/refunds',
      name: 'refunds',
      meta: { requiresAuth: true, area: 'refunds' },
      component: () => import('../views/refunds/RefundSelectView.vue'),
    },
    {
      path: '/leases/:leaseId/refunds/new',
      name: 'refund-new',
      meta: { requiresAuth: true, area: 'refunds' },
      component: () => import('../views/refunds/RefundFormView.vue'),
    },
    {
      path: '/leases/:leaseId/consultations/new',
      name: 'consultation-new',
      meta: { requiresAuth: true, area: 'refunds' },
      component: () => import('../views/consultations/ConsultationStartView.vue'),
    },
    {
      path: '/consultations/:caseId',
      name: 'consultation-case',
      meta: { requiresAuth: true, area: 'refunds' },
      component: () => import('../views/consultations/ConsultationCaseView.vue'),
    },
  ],
})

export function installAuthNavigation(instance, auth) {
  instance.beforeEach(async (to) => {
    if (auth.status === 'unknown') await auth.restore()
    if (to.meta.requiresAuth && auth.status !== 'authenticated') {
      return { name: 'login', query: { redirect: to.fullPath }, replace: true }
    }
    if (to.name === 'login' && auth.status === 'authenticated') return { name: 'home' }
  })
}

export function safeRedirect(instance, path) {
  if (typeof path !== 'string' || !path.startsWith('/') || /^\/[/\\]/.test(path)) return undefined
  const target = instance.resolve(path)
  if (!target.matched.length || ['login', 'kakao-callback', 'logout'].includes(target.name))
    return undefined
  return target.fullPath
}

export default router
