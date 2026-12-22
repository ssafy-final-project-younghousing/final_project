import { request } from './http.js'

export function kakaoLogin(authorizationCode, redirectUri) {
  return request('/auth/kakao/login', { method: 'POST', json: { authorizationCode, redirectUri } })
}

export function refreshAccess() {
  return request('/auth/refresh', { method: 'POST' })
}

export function endSession() {
  return request('/auth/logout', { method: 'POST' })
}

export function getMe() {
  return request('/users/me', { retryAuth: false })
}

export function updateMe(json) {
  return request('/users/me', { method: 'PATCH', json })
}

export function withdraw() {
  return request('/users/me', { method: 'DELETE' })
}
