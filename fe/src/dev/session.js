import { ref } from 'vue'

const key = 'housing-dev-mock-mode-v1'
export const developerMockMode = ref(import.meta.env.DEV && localStorage.getItem(key) === 'on')
export function setDeveloperMockMode(enabled) {
  if (!import.meta.env.DEV) return
  developerMockMode.value = enabled
  if (enabled) localStorage.setItem(key, 'on')
  else localStorage.removeItem(key)
}
