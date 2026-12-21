import assert from 'node:assert/strict'
import { test } from 'node:test'
import { buildBaseline } from './baseline.mjs'
import { createItineraryChecker } from './itinerary-checker.mjs'

const date = '2027-06-07'
const fixture = { trip: { days: [{ date }] } }

test('sends the complete proposed trip to the backend', async () => {
  const violations = [{ code: 'BUDGET', amountOverVnd: 1 }]
  const plan = [{ date, attractionIds: ['A', 'B'] }]
  const checker = createItineraryChecker('http://localhost:8080', async (url, request) => {
    assert.equal(url.href, 'http://localhost:8080/api/itineraries/check')
    assert.equal(request.method, 'POST')
    assert.deepEqual(JSON.parse(request.body), { fixture, plan })
    return Response.json({ violations })
  })
  assert.deepEqual(await checker.checkItinerary(fixture, plan), violations)
  assert.equal(await checker.isFeasible(fixture, plan), false)
})

test('baseline awaits feasibility results from the backend', async () => {
  const checker = createItineraryChecker('http://localhost:8080', async (_, request) => {
    const { plan } = JSON.parse(request.body)
    const violations = plan[0].attractionIds.includes('B') ? [{ code: 'OPENING_HOURS' }] : []
    return Response.json({ violations })
  })
  assert.deepEqual(await buildBaseline(fixture, ['A', 'B', 'C'], checker.isFeasible), [
    { date, attractionIds: ['A', 'C'] },
  ])
})

test('an empty itinerary has zero violations and is infeasible', async () => {
  const checker = createItineraryChecker('http://localhost:8080', async () => Response.json({ violations: [] }))
  const emptyDays = [{ date, attractionIds: [] }, { date: '2027-06-08', visits: [] }]
  assert.deepEqual(await checker.checkItinerary(fixture, emptyDays), [])
  assert.equal(await checker.isFeasible(fixture, []), false)
  assert.equal(await checker.isFeasible(fixture, emptyDays), false)
  assert.equal(await checker.isFeasible(fixture, [
    emptyDays[0], { date: '2027-06-08', visits: [{ attractionId: 'A', start: '09:00' }] },
  ]), true)
})

test('HTTP failure aborts the comparison instead of rejecting a candidate', async () => {
  const checker = createItineraryChecker('http://localhost:8080', async () => new Response(null, { status: 503 }))
  await assert.rejects(buildBaseline(fixture, ['A'], checker.isFeasible), /HTTP 503/)
})
