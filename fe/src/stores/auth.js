import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { endSession, getMe, refreshAccess, updateMe, withdraw } from '../api/auth.js'

function configuredLocalDevUserId() {
  const id = import.meta.env.DEV ? Number(import.meta.env.VITE_DEV_USER_ID || 0) : 0
  return Number.isSafeInteger(id) && id > 0 ? id : null
}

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
  const devUserId = ref(null)
  const canRefresh = computed(
    () => status.value === 'authenticated' && !signingOut.value && !devUserId.value,
  )
  let restoreFlight
  let refreshFlight
  let logoutFlight

  function setAccessToken(token) {
    if (token) devUserId.value = null
    accessToken.value = token
    tokenVersion.value += 1
  }

  function clearSession() {
    devUserId.value = null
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
    const localId = configuredLocalDevUserId()
    if (
      localId &&
      import.meta.env.VITE_LOCAL_API === 'true' &&
      localStorage.getItem('housing-dev-real-api-v1') !== 'oauth'
    ) {
      devUserId.value = localId
      restoreFlight = getMe()
        .then((profile) => {
          user.value = profile
          status.value = 'authenticated'
        })
        .catch(() => {
          clearSession()
        })
        .finally(() => {
          restoreFlight = undefined
        })
      return restoreFlight
    }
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

  function logout() {
    if (logoutFlight) return logoutFlight
    if (devUserId.value) {
      localStorage.setItem('housing-dev-real-api-v1', 'oauth')
      clearSession()
      return Promise.resolve()
    }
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

  async function updateNickname(nickname) {
    const version = sessionVersion.value
    const profile = await updateMe({ nickname })
    if (version === sessionVersion.value) user.value = profile
    return profile
  }

  /**
   * 회원 탈퇴. Access 토큰이 만료됐으면 일반 요청처럼 재발급 뒤 다시 보낸다.
   * 서버가 모든 refresh 토큰을 무효화하고 쿠키를 지우므로, 성공하면 이 탭의 세션만 비우면 된다.
   */
  async function withdrawAccount() {
    await withdraw()
    if (devUserId.value) localStorage.setItem('housing-dev-real-api-v1', 'oauth')
    clearSession()
  }

  return {
    accessToken,
    devUserId,
    user,
    status,
    sessionVersion,
    tokenVersion,
    canRefresh,
    clearSession,
    refresh,
    restore,
    logout,
    updateNickname,
    withdrawAccount,
  }
})
