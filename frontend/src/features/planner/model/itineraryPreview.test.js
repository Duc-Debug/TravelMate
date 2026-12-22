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
const trip = { itineraryId: 12, itineraryRevision: 2, budgetVnd: 50000, cityName: 'Đà Nẵng', interests: { culture: 5 } }
const generated = {
  feasible: true, canConfirm: true, violations: [],
  days: [{ date, visits: [{ attractionId: 'A', start: '08:15', end: '09:15' }] }],
}

function mockPreview(context, overrides = {}) {
  const calls = []
  const responses = {
    '/api/trip-requirements/7': trip,
    '/api/trip-requirements/options': { interests: [{ id: 'culture', name: 'Văn hóa' }] },
    '/api/recommendations': { items: [{ id: 'A' }, { id: 'B' }] },
    '/api/itineraries/generate': generated,
    '/api/trips/12/itinerary/check': { revision: 2, violations: [] },
    ...overrides,
  }
  context.mock.method(globalThis, 'fetch', async (path, options) => {
    calls.push({ path, method: options.method, body: options.body && JSON.parse(options.body) })
    const value = responses[path]
    return value instanceof Response ? value : Response.json(value)
  })
  return calls
}

test('previews ranked visits at the saved budget without changing or writing the previous plan', async context => {
  const calls = mockPreview(context)
  const original = structuredClone(itinerary)
  const preview = await createPreview(itinerary, 7, 2)
  assert.deepEqual(calls[2].body, {
    city: 'Đà Nẵng', budgetVnd: 50000, preferences: [{ interest: 'Văn hóa', weight: 5 }],
  })
  assert.deepEqual(calls[3].body.rankedAttractionIds, ['A', 'B'])
  assert.deepEqual(calls[4].body, {
    revision: 2, plan: [{ date, visits: [{ attractionId: 'A', start: '08:15' }] }],
  })
  const summary = summarizeItinerary({ ...itinerary, trip }, preview).trip
  assert.equal(summary.totalCostVnd, 50000)
  assert.equal(summary.remainingBudgetVnd, 0)
  assert.deepEqual(itinerary, original)
  assert.equal(calls.length, 5)
  assert.ok(calls.every(call => call.method !== 'PUT'))
})

for (const [name, path, response, expected] of [
  ['changed revision', '/api/trip-requirements/7', { ...trip, itineraryRevision: 3 }, /mở lại/],
  ['wrong trip', '/api/trip-requirements/7', { ...trip, itineraryId: 13 }, /mở lại/],
  ['no matches', '/api/recommendations', { items: [] }, /Không có điểm/],
  ['no visits', '/api/itineraries/generate', { days: [{ date, visits: [] }] }, /Không xếp/],
  ['generation error', '/api/itineraries/generate', Response.json({}, { status: 503 }), { status: 503 }],
  ['invalid result', '/api/itineraries/generate', { ...generated, feasible: false }, /chưa hợp lệ/],
  ['draft violation', '/api/trips/12/itinerary/check', { revision: 2, violations: [{ code: 'BUDGET' }] }, /vi phạm/],
  ['access denied', '/api/trip-requirements/7', Response.json({}, { status: 403 }), { status: 403 }],
]) {
  test('keeps the draft on ' + name, async context => {
    const calls = mockPreview(context, { [path]: response })
    const original = structuredClone(itinerary)
    await assert.rejects(createPreview(itinerary, 7, 2), expected)
    assert.deepEqual(itinerary, original)
    assert.ok(calls.every(call => call.method !== 'PUT'))
  })
}
