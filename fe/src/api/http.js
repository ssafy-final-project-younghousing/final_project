let auth
let onSessionExpired

export function configureHttpAuth(store, redirectToLogin) {
  auth = store
  onSessionExpired = redirectToLogin
}

export class ApiError extends Error {
  constructor(status, { code, message, requestId, fields } = {}) {
    super(message || '요청을 처리하지 못했어요. 잠시 후 다시 시도해 주세요.')
    this.name = 'ApiError'
    this.status = status
    this.code = code
    this.requestId = requestId
    this.fields = fields
  }
}

export function fieldError(error, name) {
  return error?.fields?.find(({ field }) => field === name)?.reason
}

async function send(path, options, accessToken) {
  if (import.meta.env.DEV) {
    const { developerMockMode } = await import('../dev/session.js')
    if (developerMockMode.value) {
      const { mockRequest } = await import('../dev/mockApi.js')
      return mockRequest(path, options)
    }
  }
  const { headers, json, ...init } = options
  const requestHeaders = new Headers(headers)
  requestHeaders.set('Accept', 'application/json')
  if (import.meta.env.DEV && auth?.devUserId && !path.startsWith('/auth/')) {
    requestHeaders.set('X-Dev-User-Id', String(auth.devUserId))
  }
  if (accessToken) requestHeaders.set('Authorization', `Bearer ${accessToken}`)
  if (json !== undefined) requestHeaders.set('Content-Type', 'application/json')

  let response
  try {
    response = await fetch(`/api${path}`, {
      ...init,
      credentials: 'same-origin',
      headers: requestHeaders,
      body: json === undefined ? init.body : JSON.stringify(json),
    })
  } catch (error) {
    if (init.signal?.aborted) throw error
    throw new ApiError(0, { message: '서버에 연결할 수 없어요. 잠시 후 다시 시도해 주세요.' })
  }

  if (response.status === 204) return undefined
  const envelope = await response.json().catch(() => null)
  init.signal?.throwIfAborted()
  if (!response.ok) throw new ApiError(response.status, envelope?.error)
  if (!envelope || !Object.hasOwn(envelope, 'data')) throw new ApiError(response.status)
  return envelope.data
}

function requiresAuth(error) {
  return error.status === 401 && error.code === 'AUTH_REQUIRED'
}

function expireSession(sessionVersion) {
  if (auth.sessionVersion !== sessionVersion || !auth.canRefresh) return
  auth.clearSession()
  onSessionExpired?.()
}

export async function request(path, { retryAuth = true, ...options } = {}) {
  if (path.startsWith('/auth/')) return send(path, options)

  const sessionVersion = auth?.sessionVersion
  const tokenVersion = auth?.tokenVersion
  try {
    return await send(path, options, auth?.accessToken)
  } catch (error) {
    if (!retryAuth || !requiresAuth(error) || !auth?.canRefresh) throw error
    if (auth.sessionVersion !== sessionVersion) throw error

    if (auth.tokenVersion === tokenVersion) {
      try {
        await auth.refresh()
      } catch (refreshError) {
        if (refreshError.status === 401) expireSession(sessionVersion)
        throw refreshError
      }
    }
    if (auth.sessionVersion !== sessionVersion || !auth.canRefresh) throw error
    options.signal?.throwIfAborted()

    const retryTokenVersion = auth.tokenVersion
    try {
      return await send(path, options, auth.accessToken)
    } catch (retryError) {
      if (requiresAuth(retryError) && auth.tokenVersion === retryTokenVersion) {
        expireSession(sessionVersion)
      }
      throw retryError
    }
  }
}
