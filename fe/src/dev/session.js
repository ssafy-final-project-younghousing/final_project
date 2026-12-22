import { ref } from 'vue'

export const presenting =
  import.meta.env.DEV && window.self !== window.top && window.name === 'housing-talk'
const key = 'housing-dev-mock-mode-v1'
export const developerMockMode = ref(
  presenting || (import.meta.env.DEV && localStorage.getItem(key) === 'on'),
)
export function setDeveloperMockMode(enabled) {
  if (!import.meta.env.DEV || presenting) return
  developerMockMode.value = enabled
  if (enabled) localStorage.setItem(key, 'on')
  else localStorage.removeItem(key)
}
