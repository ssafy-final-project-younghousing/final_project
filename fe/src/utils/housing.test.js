import { test } from 'node:test'
import assert from 'node:assert/strict'
import { expenseDraftForHome } from './housing.js'

test('a directly opened home never inherits the example loan and uses current card terms', () => {
  const draft = expenseDraftForHome({
    card: { monthlyRentManwon: 72, maintenanceFeeManwon: 12 },
    latestExpenseSummary: null,
  })
  assert.equal(draft.monthlyRentManwon, 72)
  assert.equal(draft.loanPrincipalManwon, 0)
  assert.equal(draft.loanAnnualRatePct, 0)
})
test('saved loan information is preserved while stale rent is replaced with current home terms', () => {
  const draft = expenseDraftForHome({
    card: { monthlyRentManwon: 72, maintenanceFeeManwon: 12 },
    latestExpenseSummary: {
      monthlyRentManwon: 45,
      loanPrincipalManwon: 1500,
      loanAnnualRatePct: 4,
    },
  })
  assert.equal(draft.monthlyRentManwon, 72)
  assert.equal(draft.maintenanceFeeManwon, 12)
  assert.equal(draft.loanPrincipalManwon, 1500)
})
