import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { endSession, getMe, kakaoLogin, refreshAccess } from '../api/auth.js'

function withCookieLock(action) {
  // A second tab must wait for the browser to receive the rotated cookie.
  const locks = globalThis.navigator?.locks
  return locks ? locks.request('youthhousing-auth-cookie', action) : action()
}

export const useAuthStore = defineStore('auth', () => {
  const accessToken = ref(null)
  const user = ref(null)
  const status = ref('unknown')
  const sessionVersion = ref(0)
  const tokenVersion = ref(0)
  const signingOut = ref(false)
  const canRefresh = computed(() => status.value === 'authenticated' && !signingOut.value)
  let restoreFlight
  let refreshFlight
  let logoutFlight

  function setAccessToken(token) {
    accessToken.value = token
    tokenVersion.value += 1
  }

  function clearSession() {
    sessionVersion.value += 1
    setAccessToken(null)
    user.value = null
    status.value = 'anonymous'
  }

  function refresh() {
    if (refreshFlight) return refreshFlight
    if (signingOut.value) return Promise.resolve()

    const version = sessionVersion.value
    refreshFlight = withCookieLock(refreshAccess)
      .then(({ accessToken: token }) => {
        if (sessionVersion.value === version && !signingOut.value) setAccessToken(token)
      })
      .finally(() => {
        refreshFlight = undefined
      })
    return refreshFlight
  }

  function restore() {
    if (restoreFlight) return restoreFlight
    if (status.value !== 'unknown') return Promise.resolve()

    const version = sessionVersion.value
    restoreFlight = (async () => {
      try {
        await refresh()
        if (version !== sessionVersion.value || signingOut.value) return
        const profile = await getMe()
        if (version !== sessionVersion.value || signingOut.value) return
        user.value = profile
        status.value = 'authenticated'
      } catch {
        if (version === sessionVersion.value && !signingOut.value) clearSession()
      }
    })().finally(() => {
      restoreFlight = undefined
    })
    return restoreFlight
  }

  async function login(authorizationCode, redirectUri) {
    const data = await withCookieLock(() => kakaoLogin(authorizationCode, redirectUri))
    sessionVersion.value += 1
    setAccessToken(data.accessToken)
    user.value = data.user
    status.value = 'authenticated'
    return data.isNewUser
  }

  function logout() {
    if (logoutFlight) return logoutFlight
    signingOut.value = true
    logoutFlight = (async () => {
      try {
        await refreshFlight?.catch(() => undefined)
        await withCookieLock(endSession)
      } finally {
        clearSession()
        signingOut.value = false
        logoutFlight = undefined
      }
    })()
    return logoutFlight
  }

  return {
    accessToken,
    user,
    status,
    sessionVersion,
    tokenVersion,
    canRefresh,
    clearSession,
    refresh,
    restore,
    login,
    logout,
  }
})
