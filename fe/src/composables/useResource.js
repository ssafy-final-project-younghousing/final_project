import { onScopeDispose, ref, shallowRef, watch } from 'vue'

export function useResource(load, source = () => null) {
  const data = shallowRef(null)
  const loading = ref(true)
  const error = shallowRef(null)
  let controller

  async function reload() {
    controller?.abort()
    controller = new AbortController()
    const { signal } = controller
    loading.value = true
    error.value = null
    try {
      const result = await load(source(), signal)
      if (!signal.aborted) data.value = result
    } catch (failure) {
      if (!signal.aborted) {
        data.value = null
        error.value = failure
      }
    } finally {
      if (!signal.aborted) loading.value = false
    }
  }

  watch(
    source,
    () => {
      data.value = null
      void reload()
    },
    { immediate: true },
  )
  onScopeDispose(() => controller?.abort())
  return { data, loading, error, reload }
}
