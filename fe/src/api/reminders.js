import { request } from './http.js'

/** 내 계약 만료 알림 (앱 안 알림). 도착한 알림과 예정된 알림을 알림 시각 순으로 돌려준다. */
export async function listReminders(signal) {
  return (await request('/reminders', { signal })).items
}
