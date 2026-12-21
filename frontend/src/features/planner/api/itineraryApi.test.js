import assert from 'node:assert/strict'
import { test } from 'node:test'
import { ApiError } from '../../../shared/api/httpClient.js'
import { checkItinerary, generateItinerary } from './itineraryApi.js'

const fixture = { trip: { budgetVnd: 100000 } }
const days = [{
  date: '2027-06-07',
  visits: [{ key: 1, attractionId: 'museum', start: '09:00' }],
}]

test('posts edited visits to US-06 and returns backend violations', async (context) => {
  const violations = [{ code: 'OPENING_HOURS', date: '2027-06-07', visit: 1 }]
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({ violations }))
  const { signal } = new AbortController()

  assert.deepEqual(await checkItinerary(fixture, days, signal), violations)
  const [[path, options]] = fetch.mock.calls.map(({ arguments: args }) => args)
  assert.equal(path, '/api/itineraries/check')
  assert.equal(options.method, 'POST')
  assert.equal(options.signal, signal)
  assert.deepEqual(JSON.parse(options.body), {
    fixture,
    plan: [{ date: '2027-06-07', visits: [{ attractionId: 'museum', start: '09:00' }] }],
  })
})

test('keeps HTTP and malformed response failures separate from a feasible result', async (context) => {
  const fetch = context.mock.method(globalThis, 'fetch', async () =>
    Response.json({ message: 'Invalid input' }, { status: 400 }))

  await assert.rejects(checkItinerary(fixture, days), (error) =>
    error instanceof ApiError && error.status === 400 && error.message === 'Invalid input')
  fetch.mock.mockImplementation(async () => Response.json({}))
  await assert.rejects(checkItinerary(fixture, days), /Invalid itinerary check response/)
})

test('posts ranked attractions to US-07 generate endpoint and returns scheduled days', async (context) => {
  const generated = {
    days: [{ date: '2027-06-07', visits: [{ order: 1, attractionId: 'museum', start: '09:00', end: '09:45' }] }],
    feasible: true,
    empty: false,
    canConfirm: true,
    violations: [],
  }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(generated))
  const { signal } = new AbortController()

  assert.deepEqual(await generateItinerary(fixture, ['museum'], signal), generated)
  const [[path, options]] = fetch.mock.calls.map(({ arguments: args }) => args)
  assert.equal(path, '/api/itineraries/generate')
  assert.equal(options.method, 'POST')
  assert.equal(options.signal, signal)
  assert.deepEqual(JSON.parse(options.body), {
    fixture,
    rankedAttractionIds: ['museum'],
  })
})
