const attemptKey = 'kakao-login-attempt'

export function startKakaoLogin(redirect) {
  const state = crypto.randomUUID()
  sessionStorage.setItem(attemptKey, JSON.stringify({ state, redirect }))

  window.location.assign('/api/auth/kakao/start?' + new URLSearchParams({ state }))
}

export function consumeKakaoAttempt() {
  const saved = sessionStorage.getItem(attemptKey)
  sessionStorage.removeItem(attemptKey)
  try {
    return JSON.parse(saved)
  } catch {
    return null
  }
}
