import { request } from './http.js'
import { query } from './housing.js'

export const getProfile = (signal) => request('/housing-profile', { signal })
export const saveProfile = (json) => request('/housing-profile', { method: 'PUT', json })
export const getPolicies = (conditions, signal) =>
  request(
    '/policies/recommendations' + query({ ...conditions, page: conditions.page ?? 0, size: 20 }),
    { signal },
  )
export const searchPolicies = (conditions, signal) =>
  request('/policies/search' + query({ ...conditions, page: conditions.page ?? 0, size: 20 }), {
    signal,
  })
export const getPolicy = (id, version, signal) =>
  request('/policies/' + encodeURIComponent(id) + query({ policyVersionId: version }), { signal })
export const getNotices = (conditions, signal) =>
  request('/notices' + query({ ...conditions, page: conditions.page ?? 0, size: 20 }), { signal })
export const getNotice = (id, signal) => request('/notices/' + encodeURIComponent(id), { signal })
export const comparePolicies = (json, signal) =>
  request('/policies/comparisons', { method: 'POST', json, signal })
export const medianIncome = (signal) => request('/reference/median-income', { signal })
export const askSupport = (kind, id, json, key, signal) =>
  request('/' + kind + '/' + encodeURIComponent(id) + '/ai-qa', {
    method: 'POST',
    json,
    headers: { 'Idempotency-Key': key },
    signal,
  })

export const getPolicyBookmark = (id, signal) =>
  request('/policies/' + encodeURIComponent(id) + '/bookmark', { signal })
export const savePolicyBookmark = (id, policyVersionId) =>
  request('/policies/' + encodeURIComponent(id) + '/bookmark', {
    method: 'PUT',
    json: { policyVersionId },
  })
export const removePolicyBookmark = (id) =>
  request('/policies/' + encodeURIComponent(id) + '/bookmark', { method: 'DELETE' })
export const listPolicyBookmarks = (signal, page = 0) =>
  request('/policies/bookmarks' + query({ page, size: 20 }), { signal })
