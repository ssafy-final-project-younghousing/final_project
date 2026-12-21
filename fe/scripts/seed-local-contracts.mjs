// Local API data for reviewing the actual Feat3/4 screens. Never run against deployment.
const base = 'http://localhost:3000/api'
async function request(path, method = 'GET', json, key) {
  const response = await fetch(base + path, {
    method,
    headers: {
      'X-Dev-User-Id': '1',
      'Content-Type': 'application/json',
      ...(key ? { 'Idempotency-Key': key } : {}),
    },
    ...(json === undefined ? {} : { body: JSON.stringify(json) }),
  })
  if (response.status === 204) return
  const body = await response.json()
  if (!response.ok) throw new Error(JSON.stringify(body.error))
  return body.data
}
const leases = (await request('/leases')).items
let lease = leases[0]
if (!lease) {
  const home = await request(
    '/home-cards',
    'POST',
    {
      cardLabel: '신림동 전셋집',
      addressText: '서울특별시 관악구 신림동',
      bjdCode: '1162010200',
      sggCode: '11620',
      bjdongCode: '10200',
      umdName: '신림동',
      propertyType: 'MULTI_FAMILY',
      leaseType: 'JEONSE',
      areaM2: 33,
      depositManwon: 4800,
      monthlyRentManwon: 0,
      maintenanceFeeManwon: 5,
    },
    'local-f34-home-20261221',
  )
  lease = await request(
    '/leases',
    'POST',
    {
      homeCardId: home.card.homeCardId,
      startDate: '2025-01-01',
      endDate: '2026-12-31',
      deposit: 48000000,
      monthlyRent: 0,
    },
    'local-f34-lease-20261221',
  )
  for (const check of ['MOVE_IN_REPORT', 'FIXED_DATE']) {
    await request(`/leases/${lease.leaseId}/checks/${check}`, 'PUT', {
      confirmedDate: '2025-01-02',
    })
  }
  await request(
    `/leases/${lease.leaseId}/refunds`,
    'POST',
    {
      paidOn: '2026-12-20',
      amount: 40000000,
    },
    'local-f34-refund-20261221',
  )
}
console.log(`계약 상세: http://localhost:3000/leases/${lease.leaseId}`)
console.log(`반환 상담: http://localhost:3000/leases/${lease.leaseId}/consultations/new`)
