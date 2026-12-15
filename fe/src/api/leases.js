import { request } from './http.js'

const leasePath = (id) => '/leases/' + encodeURIComponent(id)

export async function listLeases(signal, homeCardId) {
  const path = homeCardId ? '/homes/' + encodeURIComponent(homeCardId) + '/leases' : '/leases'
  return (await request(path, { signal })).items
}

export function getLease(leaseId, signal) {
  return request(leasePath(leaseId), { signal })
}

export function createLease(json, key) {
  return request('/leases', { method: 'POST', json, headers: { 'Idempotency-Key': key } })
}

export function updateLease(leaseId, json) {
  return request(leasePath(leaseId), { method: 'PATCH', json })
}

export function saveLeaseCheck(leaseId, checkType, confirmedDate) {
  return request(leasePath(leaseId) + '/checks/' + checkType, {
    method: 'PUT',
    json: { confirmedDate },
  })
}

export function deleteLease(leaseId) {
  return request(leasePath(leaseId), { method: 'DELETE' })
}
