import { createRouter, createWebHistory } from 'vue-router'
import HomeView from '../views/HomeView.vue'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    return { top: 0, left: 0 }
  },
  routes: [
    {
      path: '/',
      name: 'home',
      component: HomeView,
    },
    {
      path: '/homes',
      name: 'homes',
      meta: { area: 'homes' },
      component: () => import('../views/housing/HousingListView.vue'),
    },
    {
      path: '/homes/new',
      name: 'home-new',
      meta: { area: 'homes' },
      component: () => import('../views/housing/HomeJourneyView.vue'),
    },
    {
      path: '/homes/:homeCardId',
      name: 'home-detail',
      meta: { requiresAuth: true, area: 'homes' },
      component: () => import('../views/housing/HomeDetailView.vue'),
    },
    {
      path: '/homes/:homeCardId/edit',
      name: 'home-edit',
      meta: { requiresAuth: true, area: 'homes' },
      component: () => import('../views/housing/HomeJourneyView.vue'),
    },
    {
      path: '/homes/:homeCardId/evidence',
      name: 'home-evidence',
      meta: { requiresAuth: true, area: 'homes' },
      component: () => import('../views/housing/HomeEvidenceView.vue'),
    },
    {
      path: '/homes/:homeCardId/expenses',
      name: 'expenses',
      meta: { requiresAuth: true, area: 'homes' },
      component: () => import('../views/housing/ExpenseView.vue'),
    },
    {
      path: '/homes/:homeCardId/expenses/history',
      name: 'expense-history',
      meta: { requiresAuth: true, area: 'homes' },
      component: () => import('../views/housing/ExpenseView.vue'),
    },
    {
      path: '/homes/:homeCardId/consult',
      name: 'housing-consult',
      meta: { requiresAuth: true, area: 'homes' },
      component: () => import('../views/housing/HousingChatView.vue'),
    },
    {
      path: '/expenses',
      name: 'expense-calculator',
      meta: { area: 'homes' },
      component: () => import('../views/housing/ExpenseView.vue'),
    },
    {
      path: '/expenses/simulator',
      name: 'expense-simulator',
      meta: { area: 'homes' },
      component: () => import('../views/housing/ExpenseView.vue'),
    },
    {
      path: '/support/profile',
      name: 'support-profile',
      meta: { area: 'support' },
      component: () => import('../views/support/SupportProfileView.vue'),
    },
    {
      path: '/support/policies',
      name: 'policies',
      meta: { area: 'support' },
      component: () => import('../views/support/SupportListView.vue'),
    },
    {
      path: '/support/notices',
      name: 'notices',
      meta: { area: 'support' },
      component: () => import('../views/support/SupportListView.vue'),
    },
    {
      path: '/support/compare',
      name: 'policy-comparison',
      meta: { area: 'support' },
      component: () => import('../views/support/PolicyComparisonView.vue'),
    },
    {
      path: '/support/policies/:policyId',
      name: 'policy-detail',
      meta: { area: 'support' },
      component: () => import('../views/support/SupportDetailView.vue'),
    },
    {
      path: '/support/policies/:policyId/apply',
      name: 'policy-apply',
      meta: { area: 'support' },
      component: () => import('../views/support/SupportDetailView.vue'),
    },
    {
      path: '/support/notices/:noticeId',
      name: 'notice-detail',
      meta: { area: 'support' },
      component: () => import('../views/support/SupportDetailView.vue'),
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
      meta: { requiresAuth: true, area: 'profile' },
      component: () => import('../views/auth/ProfileView.vue'),
    },
    {
      path: '/profile/logout',
      name: 'logout',
      meta: { requiresAuth: true },
      component: () => import('../views/auth/LogoutConfirmView.vue'),
    },
    {
      path: '/profile/homes',
      name: 'saved-homes',
      meta: { requiresAuth: true, area: 'profile' },
      component: () => import('../views/auth/SavedHomesView.vue'),
    },
    {
      path: '/profile/edit',
      name: 'profile-edit',
      meta: { requiresAuth: true, area: 'profile' },
      component: () => import('../views/auth/ProfileEditView.vue'),
    },
    {
      path: '/profile/withdraw',
      name: 'withdraw',
      meta: { requiresAuth: true, area: 'profile' },
      component: () => import('../views/auth/WithdrawView.vue'),
    },
    {
      path: '/leases/:leaseId/delete',
      name: 'lease-delete',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseDeleteView.vue'),
    },
    {
      path: '/leases/:leaseId/checks/edit',
      name: 'lease-checks-edit',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseChecksView.vue'),
    },
    {
      path: '/leases/:leaseId/consultation-info',
      name: 'consultation-info',
      meta: { requiresAuth: true, area: 'profile' },
      component: () => import('../views/consultations/ConsultationStartView.vue'),
    },
    {
      path: '/consultations/:caseId/chat',
      name: 'consultation-chat',
      meta: { requiresAuth: true, area: 'refunds' },
      component: () => import('../views/consultations/ConsultationChatView.vue'),
    },
    {
      path: '/leases',
      name: 'leases',
      meta: { area: 'leases' },
      component: () => import('../views/leases/LeaseListView.vue'),
    },
    {
      path: '/homes/:homeCardId/leases',
      name: 'home-leases',
      meta: { requiresAuth: true, area: 'leases' },
      component: () => import('../views/leases/LeaseHomeView.vue'),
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
      redirect: { name: 'leases' },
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
      meta: { area: 'refunds' },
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
    if (auth.status === 'unknown') {
      if (to.name === 'home' && !to.meta.requiresAuth) void auth.restore()
      else await auth.restore()
    }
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
