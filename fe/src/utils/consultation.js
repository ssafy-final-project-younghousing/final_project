export const judgementLabels = {
  CLAIMABLE: '청구할 수 있어요',
  DIFFICULT: '청구가 어려워요',
  NEEDS_MORE_INFO: '추가 확인이 필요해요',
}

export const statusLabels = {
  NEEDS_INFO: '질문에 답하는 중',
  ANALYZING: '분석 중',
  COMPLETED: '결과 있음',
  FAILED: '분석 실패',
}

export const conditionLabels = {
  MET: '충족',
  NOT_MET: '미충족',
  UNKNOWN: '확인 필요',
}

export const sourceTypeLabels = {
  LAW: '법령',
  PRECEDENT: '판례',
  GUIDE: '안내 자료',
}

export const factSourceLabels = {
  LEASE: '계약 정보',
  MOVE_IN_CHECK: '입주 체크',
  USER: '직접 입력',
}

/** 사실 한 줄의 표시 값. 금액·날짜·선택지 값을 사람이 읽는 말로 바꾼다. */
export function factValue(fact) {
  if (fact.state === 'MISSING') return '아직 없음'
  if (fact.state === 'UNKNOWN') return '모름'
  const choice = choiceLabels[fact.value]
  if (choice) return choice
  if (/^\d{4}-\d{2}-\d{2}$/.test(fact.value)) return fact.value.replaceAll('-', '. ') + '.'
  if (['DEPOSIT', 'REMAINING'].includes(fact.key) && /^\d+$/.test(fact.value)) {
    return new Intl.NumberFormat('ko-KR').format(Number(fact.value)) + '원'
  }
  return fact.value
}

const choiceLabels = {
  NONE: '없음',
  EXISTS: '있음',
  JOINED: '가입',
  NOT_JOINED: '미가입',
  NORMAL: '주거용·위반 없음',
  VIOLATION: '위반건축물',
  NON_RESIDENTIAL: '주거용 아닌 용도',
  NO_MOVE_IN: '전입신고 불가',
}

/** ISO 시각을 한국 날짜·시각으로 */
export function displayDateTime(instant) {
  return new Intl.DateTimeFormat('ko-KR', {
    timeZone: 'Asia/Seoul',
    dateStyle: 'medium',
    timeStyle: 'short',
  }).format(new Date(instant))
}
