const ageLabels = {
  UNDER_19: '19세 미만',
  AGE_19_34: '19~34세',
  AGE_35_39: '35~39세',
  AGE_40_PLUS: '40세 이상',
}
const householdLabels = {
  YOUTH_SINGLE: '청년 1인 가구',
  SINGLE: '1인 가구',
  NEWLYWED: '신혼부부',
  MULTI_CHILD: '다자녀 가구',
  GENERAL: '일반 가구',
}
const incomeLabels = {
  BELOW_50: '중위소득 50% 이하',
  BETWEEN_50_100: '중위소득 50~100%',
  BETWEEN_100_150: '중위소득 100~150%',
  ABOVE_150: '중위소득 150% 초과',
}

export function contextualQuestion(question, store) {
  const parts = []
  if (store.policyFilters.ageBand)
    parts.push(ageLabels[store.policyFilters.ageBand] || store.policyFilters.ageBand)
  if (store.policyFilters.householdType) {
    parts.push(
      householdLabels[store.policyFilters.householdType] || store.policyFilters.householdType,
    )
  }
  if (store.policyFilters.regionSido || store.policyFilters.regionSigungu) {
    parts.push(
      [store.policyFilters.regionSido, store.policyFilters.regionSigungu].filter(Boolean).join(' '),
    )
  }
  if (store.policyFilters.incomeBand) {
    parts.push(incomeLabels[store.policyFilters.incomeBand] || store.policyFilters.incomeBand)
  }
  if (store.policyFilters.isHomeless === true) parts.push('무주택')
  if (store.policyFilters.isHomeless === false) parts.push('무주택 아님')
  if (store.policyFilters.householdSize) parts.push(store.policyFilters.householdSize + '인 가구')
  const lease = store.supportHome?.home?.leaseType
  if (lease === 'JEONSE' || lease === 'MONTHLY_RENT')
    parts.push(lease === 'JEONSE' ? '전세' : '월세')
  const context = parts.length ? '검색 조건(' + parts.join(', ') + ') 기준으로 ' : ''
  return context.length + question.length <= 500 ? context + question : question
}

export function citationLabel(key) {
  return (
    {
      targetText: '지원 대상',
      applicationText: '신청 방법',
      selectionText: '선정 기준',
      benefitText: '지원 내용',
      summaryText: '정책 요약',
    }[key] || key
  )
}
