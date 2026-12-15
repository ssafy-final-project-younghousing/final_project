import { request } from './http.js'

const refundPath = (leaseId) => '/leases/' + encodeURIComponent(leaseId) + '/refunds'

export function createRefund(leaseId, json, key) {
  return request(refundPath(leaseId), { method: 'POST', json, headers: { 'Idempotency-Key': key } })
}

export function deleteRefund(leaseId, refundId) {
  return request(refundPath(leaseId) + '/' + encodeURIComponent(refundId), { method: 'DELETE' })
}
