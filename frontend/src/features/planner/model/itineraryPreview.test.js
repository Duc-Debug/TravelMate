import assert from 'node:assert/strict'
import { test } from 'node:test'
import { createPreview } from './itineraryPreview.js'
import { summarizeItinerary } from './itinerarySummary.js'

const date = '2027-06-07'
const itinerary = {
  tripId: 12, revision: 2, budgetVnd: 50000,
  days: [{ date, startPointId: 'O', start: '08:00', end: '17:00' }],
  attractions: ['A', 'B', 'C'].map((id, i) => ({
    id, feeVnd: [50000, 40000, 60000][i], active: true, visitMinutes: 60,
  })),
  travelLegs: [{ from: 'O', to: 'A', minutes: 15 }],
  plan: [{ date, visits: [{ attractionId: 'C', start: '09:00' }] }],
}
const previewPath = '/api/trips/12/itinerary/preview'
const generated = {
  feasible: true, canConfirm: true, violations: [],
  days: [{ date, visits: [{ attractionId: 'A', start: '08:15', end: '09:15' }] }],
}

function mockPreview(context, value = generated) {
  const calls = []
  context.mock.method(globalThis, 'fetch', async (path, options) => {
    calls.push({ path, method: options.method, body: JSON.parse(options.body), signal: options.signal })
    return value instanceof Response ? value : Response.json(value)
  })
  return calls
}

test('previews ranked visits at the saved budget without changing or writing the previous plan', async context => {
  const calls = mockPreview(context)
  const original = structuredClone(itinerary)
  const { signal } = new AbortController()
  const preview = await createPreview(itinerary, 2, signal)
  assert.deepEqual(calls, [{ path: previewPath, method: 'POST', body: { revision: 2 }, signal }])
  const summary = summarizeItinerary({ ...itinerary, trip: { budgetVnd: itinerary.budgetVnd } }, preview).trip
  assert.equal(summary.totalCostVnd, 50000)
  assert.equal(summary.remainingBudgetVnd, 0)
  assert.deepEqual(itinerary, original)
})

for (const [name, response, expected] of [
  ['changed revision', Response.json({ code: 'STALE_ITINERARY' }, { status: 409 }), { status: 409 }],
  ['wrong date', { ...generated, days: [{ ...generated.days[0], date: '2027-06-08' }] }, /không khớp/],
  ['unknown attraction', { ...generated, days: [{ date, visits: [{ attractionId: 'D' }] }] }, /không khớp/],
  ['no visits', { ...generated, canConfirm: false, days: [{ date, visits: [] }] }, /Không xếp/],
  ['generation error', Response.json({}, { status: 503 }), { status: 503 }],
  ['invalid result', { ...generated, feasible: false }, /chưa hợp lệ/],
  ['draft violation', { ...generated, violations: [{ code: 'BUDGET' }] }, /chưa hợp lệ/],
  ['access denied', Response.json({}, { status: 404 }), { status: 404 }],
]) {
  test('keeps the draft on ' + name, async context => {
    const calls = mockPreview(context, response)
    const original = structuredClone(itinerary)
    await assert.rejects(createPreview(itinerary, 2), expected)
    assert.deepEqual(itinerary, original)
    assert.equal(calls.length, 1)
    assert.equal(calls[0].method, 'POST')
  })
}
