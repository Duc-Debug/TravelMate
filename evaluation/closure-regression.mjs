import assert from 'node:assert/strict'
import { buildBaseline } from './baseline.mjs'
import { buildFixture } from './fixtures.mjs'
import { createItineraryChecker } from './itinerary-checker.mjs'
import { createTravelMatePlanner } from './travelmate-planner.mjs'

const baseUrl = process.argv[2] ?? 'http://localhost:8080'
const checker = createItineraryChecker(baseUrl)
const planner = createTravelMatePlanner(baseUrl)
const results = []
for (const date of ['2027-06-01', '2027-06-02', '2027-06-03']) {
  for (const closed of date === '2027-06-02' ? [false, true] : [false]) {
    const fixture = buildFixture('CR-01', [1, 1, 100000, 'V5'])
    fixture.trip.days[0].date = date
    fixture.attractions[0].openingWindowsByDate = { [date]: closed ? [] : [['09:00', '17:00']] }
    const bl = await buildBaseline(fixture, ['A'], checker.isFeasible)
    const { plan: tm } = await planner.generatePlan(fixture, ['A'])
    for (const plan of [bl, tm]) {
      assert.deepEqual(plan, [{ date, attractionIds: closed ? [] : ['A'] }])
      assert.deepEqual(await checker.checkItinerary(fixture, plan), [])
    }
    results.push({ date, closed, bl, tm })
  }
}
console.log(JSON.stringify(results, null, 2))
