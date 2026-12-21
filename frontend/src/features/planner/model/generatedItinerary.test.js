import assert from 'node:assert/strict'
import { test } from 'node:test'
import { summarizeGeneratedDay, summarizeGeneratedItinerary } from './generatedItinerary.js'

const day = { date: '2027-06-07', visits: [
  { attractionId: 'A', start: '09:00', end: '10:00', travelMinutes: 20, waitingMinutes: 40, feeVnd: 30000 },
  { attractionId: 'B', start: '10:25', end: '10:55', travelMinutes: 25, waitingMinutes: 0, feeVnd: 50000 },
] }

test('summarizes generated visits including waiting, directed travel and fees', () => {
  assert.deepEqual(summarizeGeneratedDay(day), {
    visitCount: 2, travelMinutes: 45, waitingMinutes: 40, visitMinutes: 90, totalCostVnd: 80000,
  })
  const summary = summarizeGeneratedItinerary({ days: [day, { visits: [] }], budgetVnd: 100000, totalFeeVnd: 80000 })
  assert.equal(summary.totalVisitCount, 2)
  assert.equal(summary.totalWaitingMinutes, 40)
  assert.equal(summary.remainingBudgetVnd, 20000)
})

test('retains empty day and zero budget totals', () => {
  const summary = summarizeGeneratedItinerary({ days: [{ visits: [] }], budgetVnd: 0, totalFeeVnd: 0 })
  assert.equal(summary.totalVisitCount, 0)
  assert.equal(summary.totalTravelMinutes, 0)
  assert.equal(summary.remainingBudgetVnd, 0)
})
