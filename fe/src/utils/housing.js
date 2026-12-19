export const won = (value) =>
  value == null ? '확인 필요' : Number(value).toLocaleString('ko-KR') + '원'
export const manwon = (value) =>
  value == null ? '확인 필요' : Number(value).toLocaleString('ko-KR') + '만 원'
export const propertyOptions = [
  { value: 'APARTMENT', label: '아파트' },
  { value: 'OFFICETEL', label: '오피스텔' },
  { value: 'MULTI_FAMILY', label: '연립·다세대' },
  { value: 'SINGLE_FAMILY', label: '단독·다가구' },
]
export const leaseOptions = [
  { value: 'MONTHLY_RENT', label: '월세' },
  { value: 'JEONSE', label: '전세' },
]
export const stateLabel = (state) =>
  ({ LIKELY: '조건 부합 추정', REVIEW_REQUIRED: '조건 확인 필요', NOT_ELIGIBLE: '조건 불일치' })[
    state
  ] || '확인 필요'
export function safeExternalUrl(value) {
  try {
    const url = new URL(value)
    return ['https:', 'http:'].includes(url.protocol) ? url.href : null
  } catch {
    return null
  }
}
export function expenseInput(values) {
  return {
    ...values,
    loanTermMonths: values.loanRepaymentType === 'EQUAL_P_I' ? Number(values.loanTermMonths) : null,
    manualLoanPaymentManwon:
      values.loanRepaymentType === 'MANUAL' ? Number(values.manualLoanPaymentManwon) : null,
  }
}
