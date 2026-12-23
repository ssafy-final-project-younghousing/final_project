import { request } from './http.js'

export function query(values = {}) {
  const result = new URLSearchParams()
  Object.entries(values).forEach(([key, value]) => {
    if (value !== null && value !== undefined && value !== '') result.set(key, value)
  })
  return result.size ? '?' + result : ''
}
const home = (id) => '/home-cards/' + encodeURIComponent(id)
export const listHomes = (signal, page = 0) =>
  request('/home-cards' + query({ page, size: 20 }), { signal })
export const getHome = (id, signal) => request(home(id), { signal })
export const createHome = (json, key) =>
  request('/home-cards', { method: 'POST', json, headers: { 'Idempotency-Key': key } })
export const updateHome = (id, json) => request(home(id), { method: 'PATCH', json })
export const deleteHome = (id) => request(home(id), { method: 'DELETE' })
export const compareHome = (id, signal, months = 12) =>
  request(home(id) + '/comparison' + query({ months, limit: 20 }), { signal })
export const previewExpense = (json, signal) =>
  request('/expenses/preview', { method: 'POST', json, signal })
export const simulateExpense = (json, signal) =>
  request('/expenses/simulations', { method: 'POST', json, signal })
export const saveExpense = (id, json, key) =>
  request(home(id) + '/expenses', { method: 'POST', json, headers: { 'Idempotency-Key': key } })
export const expenseHistory = (id, signal, page = 0) =>
  request(home(id) + '/expenses' + query({ page, size: 20 }), { signal })
export const searchAddresses = (q, signal) =>
  request('/addresses/search' + query({ query: q, size: 10 }), { signal })
export const getRates = (signal, propertyType = 'ALL') =>
  request('/reference/jeonse-loan-rates' + query({ propertyType }), { signal })
export const housingAnalysis = (id, json, key) =>
  request(home(id) + '/ai-analysis', { method: 'POST', json, headers: { 'Idempotency-Key': key } })
export const getBuilding = (values, signal) =>
  request('/buildings/lookup' + query(values), { signal })
export const getTransactions = (bjdCode, values, signal) =>
  request('/map/dongs/' + encodeURIComponent(bjdCode) + '/transactions' + query(values), { signal })

export const getDongClusters = (bounds, signal) =>
  request('/map/dong-clusters' + query(bounds), { signal })

export async function getHexClusters(params, { signal, etag } = {}) {
  if (import.meta.env.DEV) {
    const { developerMockMode } = await import('../dev/session.js')
    if (developerMockMode.value) {
      const { mockRequest } = await import('../dev/mockApi.js')
      const data = await mockRequest('/map/hex-clusters' + query(params), { signal })
      return { notModified: false, etag: data.diagnostics?.etag || null, data }
    }
  }
  const headers = new Headers({ Accept: 'application/json' })
  if (etag) headers.set('If-None-Match', etag)
  const response = await fetch('/api/map/hex-clusters' + query(params), {
    method: 'GET',
    credentials: 'same-origin',
    headers,
    signal,
  })
  if (response.status === 304) {
    return { notModified: true, etag: response.headers.get('ETag') || etag }
  }
  const envelope = await response.json().catch(() => null)
  signal?.throwIfAborted()
  if (!response.ok || !envelope || !Object.hasOwn(envelope, 'data')) {
    throw new Error(envelope?.error?.message || '생활권 육각 시세를 불러오지 못했어요.')
  }
  return {
    notModified: false,
    etag: response.headers.get('ETag') || envelope.data.diagnostics?.etag || null,
    data: envelope.data,
  }
}
