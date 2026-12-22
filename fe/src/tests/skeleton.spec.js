import { describe, it, expect } from 'vitest'
import { mount } from '@vue/test-utils'
import { defineComponent, ref } from 'vue'
import { createRouter, createMemoryHistory } from 'vue-router'
import ResourceState from '../components/common/ResourceState.vue'
import LoadingSkeleton from '../components/common/LoadingSkeleton.vue'
import UserAvatar from '../components/common/UserAvatar.vue'
import HomeCard from '../components/housing/HomeCard.vue'
import { vSkeleton } from '../directives/skeleton.js'

const router = () =>
  createRouter({
    history: createMemoryHistory(),
    routes: [
      { path: '/', component: { template: '<div />' } },
      { path: '/homes/:homeCardId', name: 'home-detail', component: { template: '<div />' } },
      { path: '/leases/:leaseId', name: 'lease-detail', component: { template: '<div />' } },
    ],
  })

describe('content skeleton lifecycle', () => {
  it.each([
    'home',
    'homes',
    'leases',
    'records',
    'policies',
    'places',
    'addresses',
    'table',
    'stats',
    'chat',
    'answer',
    'map',
    'form',
    'lease-form',
    'checks',
    'refund-form',
    'home-detail',
    'evidence',
    'lease-detail',
    'policy-detail',
    'rows',
    'detail',
  ])('renders the %s layout without exposing interactive placeholders', (layout) => {
    const wrapper = mount(LoadingSkeleton, { props: { layout }, global: { plugins: [router()] } })
    expect(wrapper.attributes('aria-busy')).toBe('true')
    expect(wrapper.find('[inert][aria-hidden="true"]').exists()).toBe(true)
    wrapper.unmount()
  })

  it('uses the real HomeCard geometry and prevents placeholder interaction', () => {
    const wrapper = mount(LoadingSkeleton, {
      props: { layout: 'homes', count: 2 },
      global: { plugins: [router()] },
    })
    expect(wrapper.findAllComponents(HomeCard)).toHaveLength(2)
    expect(wrapper.find('.housing-card-grid').attributes('inert')).toBeDefined()
    expect(wrapper.findAll('.home-card.panel')).toHaveLength(2)
    expect(wrapper.attributes('role')).toBe('status')
    expect(wrapper.attributes('aria-busy')).toBe('true')
    wrapper.unmount()
  })
  it('masks retained content without replacing nodes and restores it after refresh', async () => {
    const Host = defineComponent({
      directives: { skeleton: vSkeleton },
      setup() {
        return { loading: ref(false) }
      },
      template:
        '<section v-skeleton="loading"><h2>받아온 제목</h2><button>자세히 보기</button></section>',
    })
    const wrapper = mount(Host)
    const heading = wrapper.find('h2').element
    wrapper.vm.loading = true
    await wrapper.vm.$nextTick()
    expect(wrapper.classes()).toContain('skeleton-content')
    expect(wrapper.attributes('inert')).toBeDefined()
    expect(wrapper.attributes('aria-hidden')).toBe('true')
    expect(wrapper.find('h2').element).toBe(heading)
    wrapper.vm.loading = false
    await wrapper.vm.$nextTick()
    expect(wrapper.classes()).not.toContain('skeleton-content')
    expect(wrapper.attributes('inert')).toBeUndefined()
    expect(wrapper.attributes('aria-hidden')).toBeUndefined()
    expect(wrapper.find('h2').element).toBe(heading)
    wrapper.unmount()
  })
  it('replaces loading with a recoverable error and then clears the skeleton', async () => {
    const wrapper = mount(ResourceState, { props: { loading: true, skeleton: 'table' } })
    expect(wrapper.find('table').exists()).toBe(true)
    await wrapper.setProps({
      loading: false,
      error: Object.assign(new Error('연결 실패'), { status: 503 }),
    })
    expect(wrapper.find('[aria-busy]').exists()).toBe(false)
    await wrapper.find('button').trigger('click')
    expect(wrapper.emitted('retry')).toHaveLength(1)
    await wrapper.setProps({ error: null })
    expect(wrapper.find('[role="status"]').exists()).toBe(false)
    wrapper.unmount()
  })
  it('announces a refresh without rendering a duplicate placeholder layout', () => {
    const wrapper = mount(ResourceState, { props: { loading: true, hasContent: true } })
    expect(wrapper.find('.skeleton-layout').exists()).toBe(false)
    expect(wrapper.find('[role="status"]').classes()).toContain('visually-hidden')
    wrapper.unmount()
  })
  it('keeps the avatar box occupied until load, including failures and changed URLs', async () => {
    const wrapper = mount(UserAvatar, { props: { name: '사용자', src: '/first.png' } })
    expect(wrapper.find('.avatar-placeholder').exists()).toBe(true)
    await wrapper.find('img').trigger('load')
    expect(wrapper.find('.avatar-placeholder').exists()).toBe(false)
    await wrapper.setProps({ src: '/second.png' })
    expect(wrapper.find('.avatar-placeholder').exists()).toBe(true)
    await wrapper.find('img').trigger('error')
    expect(wrapper.find('.avatar-placeholder').exists()).toBe(false)
    expect(wrapper.text()).toBe('사')
    wrapper.unmount()
  })
})
