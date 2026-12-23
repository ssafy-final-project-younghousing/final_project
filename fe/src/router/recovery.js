import { ref } from 'vue'

export const failedPage = ref('')
const lastRetry = 'housing:route-retry-at'
const chunkError =
  /failed to fetch dynamically imported module|error loading dynamically imported module|importing a module script failed|unable to preload css|loading chunk .* failed/i

export function installRouteRecovery(router, browser = window) {
  router.afterEach((_to, _from, failure) => {
    if (!failure) failedPage.value = ''
  })
  router.onError((error, to) => {
    if (!chunkError.test(error.message)) return
    const target = new URL(router.resolve(to.fullPath).href, browser.location.href)
    if (target.origin !== browser.location.origin) return
    failedPage.value = target.href
    // Persist only the timestamp, never the destination or OAuth parameters.
    try {
      const now = Date.now()
      if (now - Number(browser.sessionStorage.getItem(lastRetry)) < 30000) return
      browser.sessionStorage.setItem(lastRetry, String(now))
    } catch {
      return
    }
    if (browser.location.href === target.href) browser.location.reload()
    else browser.location.assign(target.href)
  })
}
