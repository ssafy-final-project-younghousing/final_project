import { homeRegion } from '../utils/homeRegion.js'
import { computed, reactive, watch, ref } from 'vue'
import { useAuthStore } from './auth.js'
import { defineStore } from 'pinia'

export const useHousingStore = defineStore('housing-journey', () => {
  const selectedHomeId = ref(null)
  const expenseHomeId = ref(null)
  function setExpenseDraft(homeId, values) {
    expenseHomeId.value = homeId == null ? null : String(homeId)
    Object.assign(expense, values)
  }
  const home = reactive({
    cardLabel: '',
    addressText: '',
    bjdCode: '',
    sggCode: '',
    bjdongCode: '',
    umdName: '',
    propertyType: null,
    leaseType: 'MONTHLY_RENT',
    areaM2: '',
    depositManwon: '',
    monthlyRentManwon: '',
    maintenanceFeeManwon: '',
  })
  const expense = reactive({
    monthlyRentManwon: 45,
    maintenanceFeeManwon: 8,
    loanPrincipalManwon: 1500,
    loanAnnualRatePct: 4,
    loanRepaymentType: 'INTEREST_ONLY',
    loanTermMonths: null,
    manualLoanPaymentManwon: null,
    incomeBand: null,
  })
  const profile = reactive({
    ageBand: null,
    birthYear: null,
    regionSido: null,
    regionSigungu: null,
    bjdCode: null,
    preferredRegions: [],
    householdType: null,
    householdSize: null,
    incomeBand: null,
    isHomeless: null,
  })
  const supportHome = ref(null)
  const resumeHome = ref(null)
  const supportProfile = computed(() => supportHome.value?.conditions ?? profile)
  const policyFilters = computed(() =>
    supportHome.value?.regionOnly ? supportHome.value.region : supportProfile.value,
  )
  function exploreSupport(card, from, draft = null) {
    const region = homeRegion(card?.addressText)
    if (!region) {
      supportHome.value = null
      return
    }
    const { cardLabel, addressText, areaM2, leaseType, depositManwon, monthlyRentManwon } = card
    supportHome.value = {
      home: { cardLabel, addressText, areaM2, leaseType, depositManwon, monthlyRentManwon },
      from,
      draft,
      region,
      loaded: false,
      regionOnly: true,
      conditions: { ...profile, ...region, bjdCode: null, preferredRegions: [] },
    }
  }
  function leaveSupport(path) {
    resumeHome.value = supportHome.value?.from === path ? supportHome.value.draft : null
    supportHome.value = null
  }
  const initialHome = { ...home }
  function resetHome() {
    for (const key of Object.keys(home)) if (!(key in initialHome)) delete home[key]
    Object.assign(home, initialHome)
  }
  const initialExpense = { ...expense }
  const initialProfile = { ...profile, preferredRegions: [] }
  const auth = useAuthStore()
  watch(
    () => auth.sessionVersion,
    () => {
      // Keep an anonymous draft through login, clear private drafts after sign-out.
      if (auth.status === 'anonymous') {
        supportHome.value = resumeHome.value = null
        selectedHomeId.value = null
        expenseHomeId.value = null
        resetHome()
        Object.assign(expense, initialExpense)
        Object.assign(profile, { ...initialProfile, preferredRegions: [] })
      }
    },
    { flush: 'post' },
  )
  return {
    supportHome,
    resumeHome,
    supportProfile,
    policyFilters,
    exploreSupport,
    leaveSupport,
    resetHome,
    home,
    expense,
    profile,
    expenseHomeId,
    setExpenseDraft,
    selectedHomeId,
  }
})
