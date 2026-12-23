export function cleanAddress(value) {
  return (value ?? '').trim().replace(/(\S+[동읍면리구시군])(?:\s+\1)+$/u, '$1')
}

export function homeName(card) {
  const label = card?.cardLabel?.trim()
  if (/^배포검증(?:_\d+)?$/.test(label)) return cleanAddress(card.addressText) || '임대차 계약'
  return label || cleanAddress(card?.addressText) || '저장한 집'
}
