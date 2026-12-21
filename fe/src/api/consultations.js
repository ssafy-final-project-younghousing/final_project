import { request } from './http.js'

const casePath = (id) => '/consultations/' + encodeURIComponent(id)

export async function listConsultations(leaseId, signal) {
  return (await request('/leases/' + encodeURIComponent(leaseId) + '/consultations', { signal }))
    .items
}

/** B-08 상담 시작. 보내지 않은 선택 항목은 서버가 질문으로 다시 묻는다. */
export function startConsultation(leaseId, json) {
  return request('/leases/' + encodeURIComponent(leaseId) + '/consultations', {
    method: 'POST',
    json,
  })
}

export function getConsultation(caseId, signal) {
  return request(casePath(caseId), { signal })
}

/** B-09 추가 질문 답변. unknown=true면 "모름". */
export function answerConsultation(caseId, json, signal) {
  return request(casePath(caseId) + '/answers', { method: 'POST', json, signal })
}

/** 재분석 (실패했거나 결과를 다시 받고 싶을 때) */
export function reanalyzeConsultation(caseId, signal) {
  return request(casePath(caseId) + '/analyses', { method: 'POST', signal })
}

export function saveConsultationFacts(caseId, json) {
  return request(casePath(caseId) + '/facts', { method: 'PATCH', json })
}

export function sendConsultationMessage(caseId, question, signal, history = []) {
  return request(casePath(caseId) + '/messages', {
    method: 'POST',
    json: { question, history },
    signal,
  })
}
