const attemptKey = 'kakao-login-attempt'

export function kakaoRedirectUri() {
  return import.meta.env.VITE_KAKAO_REDIRECT_URI?.trim() || `${window.location.origin}/api/auth/kakao/callback`
}

export function startKakaoLogin(clientId, redirect) {
  const state = crypto.randomUUID()
  sessionStorage.setItem(attemptKey, JSON.stringify({ state, redirect }))

  const url = new URL('https://kauth.kakao.com/oauth/authorize')
  url.search = new URLSearchParams({
    client_id: clientId,
    redirect_uri: kakaoRedirectUri(),
    response_type: 'code',
    state,
  }).toString()
  window.location.assign(url)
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
