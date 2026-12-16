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
  return card?.cardLabel || card?.addressText || '저장한 집'
}
