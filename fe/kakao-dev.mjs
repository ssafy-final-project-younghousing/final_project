import { URL } from 'node:url'
const callback = 'http://localhost:3000/api/auth/kakao/callback'
const cookie = 'kakao_dev_state'
const attrs = '; Path=/api/auth/kakao; HttpOnly; SameSite=Lax'

// Render v0.1.2의 코드 교환 API를 사용하는 로컬 개발 전용 연결.
export function kakaoDev(target, clientId) {
  return {
    name: 'kakao-local-render',
    apply: 'serve',
    configureServer(server) {
      server.middlewares.use(async (req, res, next) => {
        const { pathname, searchParams } = new URL(req.url, callback)
        if (
          req.method !== 'GET' ||
          !['/api/auth/kakao/start', '/api/auth/kakao/callback'].includes(pathname)
        )
          return next()
        res.setHeader('Cache-Control', 'no-store')
        res.setHeader('Referrer-Policy', 'no-referrer')
        const redirect = (location) => {
          res.writeHead(302, { Location: location })
          res.end()
        }
        if (req.headers.host !== 'localhost:3000' || !clientId) {
          res.writeHead(400)
          return res.end('Use localhost:3000 and configure VITE_KAKAO_REST_API_KEY.')
        }
        const state = searchParams.get('state')
        const valid = /^[a-f0-9]{8}(-[a-f0-9]{4}){3}-[a-f0-9]{12}$/i.test(state)
        if (pathname.endsWith('/start')) {
          if (!valid) return redirect('/auth/kakao/callback?reason=failed')
          res.setHeader('Set-Cookie', cookie + '=' + state + attrs + '; Max-Age=600')
          return redirect(
            'https://kauth.kakao.com/oauth/authorize?' +
              new URLSearchParams({
                client_id: clientId,
                redirect_uri: callback,
                response_type: 'code',
                state,
              }),
          )
        }
        const clear = cookie + '=' + attrs + '; Max-Age=0'
        res.setHeader('Set-Cookie', clear)
        const failure = '/auth/kakao/callback?reason=failed'
        if (!valid || !req.headers.cookie?.split(/;\s*/).includes(cookie + '=' + state))
          return redirect(failure)
        const authorizationCode = searchParams.get('code')
        if (!authorizationCode || searchParams.has('error'))
          return redirect('/auth/kakao/callback?reason=cancelled')
        try {
          const result = await globalThis.fetch(target + '/api/auth/kakao/login', {
            method: 'POST',
            redirect: 'error',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ authorizationCode, redirectUri: callback }),
          })
          const cookies = result.headers
            .getSetCookie()
            .filter((value) => value.startsWith('refresh_token='))
          await result.body?.cancel()
          if (!result.ok || !cookies.length) {
            server.config.logger.warn('Render Kakao login failed (HTTP ' + result.status + ')')
            return redirect(failure)
          }
          res.setHeader('Set-Cookie', [clear, ...cookies])
          return redirect('/auth/kakao/callback?state=' + state)
        } catch {
          return redirect(failure)
        }
      })
    },
  }
}
