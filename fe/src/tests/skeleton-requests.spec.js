import { afterEach, describe, expect, it, vi } from 'vitest'
import { mount, flushPromises } from '@vue/test-utils'
import { createPinia } from 'pinia'
import { createRouter, createMemoryHistory } from 'vue-router'
import PolicyComparisonView from '../views/support/PolicyComparisonView.vue'
import { comparePolicies } from '../api/support.js'
vi.mock('../api/support.js', () => ({ comparePolicies: vi.fn() }))
let wrapper
function deferred() {
  let resolve, reject
  const promise = new Promise((a, b) => {
    resolve = a
    reject = b
  })
  return { promise, resolve, reject }
}
async function render() {
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/policies', name: 'policies', component: { template: '<div />' } },
    ],
  })
  wrapper = mount(PolicyComparisonView, {
    global: { plugins: [createPinia(), router], stubs: { SupportConditionsForm: true } },
  })
  await flushPromises()
}
afterEach(() => {
  wrapper?.unmount()
  vi.resetAllMocks()
})
describe('skeleton request ownership', () => {
  it('keeps the latest response and skeleton state when an older request completes late', async () => {
    const a = deferred(),
      b = deferred()
    comparePolicies.mockReturnValueOnce(a.promise).mockReturnValueOnce(b.promise)
    await render()
    await wrapper.find('form').trigger('submit')
    expect(wrapper.find('[aria-busy="true"]').exists()).toBe(true)
    await wrapper.find('form').trigger('submit')
    expect(comparePolicies.mock.calls[0][1].aborted).toBe(true)
    b.resolve({ status: 'NO_CHANGE', items: [] })
    await flushPromises()
    expect(wrapper.find('[aria-busy="true"]').exists()).toBe(false)
    a.resolve({ status: 'INCOMPLETE', counts: {}, items: [] })
    await flushPromises()
    expect(wrapper.text()).toContain('변경한 조건이 없어요')
    expect(wrapper.text()).not.toContain('확인할 정책 자료가 부족해요')
  })
  it('leaves loading on failure and aborts an unresolved request when leaving the screen', async () => {
    const pending = deferred()
    comparePolicies
      .mockRejectedValueOnce(new Error('자료를 가져오지 못했어요'))
      .mockReturnValueOnce(pending.promise)
    await render()
    await wrapper.find('form').trigger('submit')
    await flushPromises()
    expect(wrapper.find('[aria-busy="true"]').exists()).toBe(false)
    expect(wrapper.find('[role="alert"]').text()).toContain('자료를 가져오지 못했어요')
    await wrapper.find('form').trigger('submit')
    const signal = comparePolicies.mock.calls[1][1]
    expect(signal.aborted).toBe(false)
    wrapper.unmount()
    wrapper = null
    expect(signal.aborted).toBe(true)
  })
})
