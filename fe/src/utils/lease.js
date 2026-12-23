const moneyFormatter = new Intl.NumberFormat('ko-KR')
const koreaDateFormatter = new Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Seoul' })

export const checkLabels = {
  MOVE_IN_REPORT: '전입신고',
  FIXED_DATE: '확정일자',
}

export function won(amount) {
  return moneyFormatter.format(amount) + '원'
}

export function displayDate(date) {
  return date ? date.replaceAll('-', '. ') + '.' : '미등록'
}

export function todayInKorea() {
  return koreaDateFormatter.format(new Date())
}

export function homeName(card) {
  if (/^배포검증(?:_\d+)?$/.test(card?.cardLabel)) return card.addressText || '임대차 계약'
  return card?.cardLabel || card?.addressText || '저장한 집'
}

/** 한국 날짜 기준 오늘부터 종료일까지 남은 날 수 (지났으면 음수) */
export function daysUntil(date, today = todayInKorea()) {
  return Math.round((Date.parse(date) - Date.parse(today)) / 86_400_000)
}

/** D-day 표시: D-30, D-day, D+3 */
export function dDayLabel(days) {
  if (days === 0) return 'D-day'
  return days > 0 ? 'D-' + days : 'D+' + -days
}
