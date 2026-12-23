import { ref } from 'vue'

export const presenting =
  import.meta.env.DEV && window.self !== window.top && window.name === 'housing-talk'
export const developerMockMode = ref(presenting)
export function setDeveloperMockMode(enabled) {
  if (!import.meta.env.TEST || presenting) return
  developerMockMode.value = enabled
}
