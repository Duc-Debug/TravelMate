import assert from 'node:assert/strict'
import { test } from 'node:test'
import { ApiError } from '../../../shared/api/httpClient.js'
import { checkItinerary, confirmItinerary, generateItinerary, openItinerary, previewItinerary, replaceItinerary, saveItinerary } from './itineraryApi.js'

const days = [{
  date: '2027-06-07',
  visits: [{ key: 1, attractionId: 'museum', start: '09:00' }],
}]

test('posts edited visits to US-06 and returns backend violations', async (context) => {
  const violations = [{ code: 'OPENING_HOURS', date: '2027-06-07', visit: 1 }]
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({ revision: 2, violations }))
  const { signal } = new AbortController()

  assert.deepEqual(await checkItinerary(12, 2, days, signal), violations)
  const [[path, options]] = fetch.mock.calls.map(({ arguments: args }) => args)
  assert.equal(path, '/api/trips/12/itinerary/check')
  assert.equal(options.method, 'POST')
  assert.equal(options.signal, signal)
  assert.deepEqual(JSON.parse(options.body), {
    revision: 2,
    plan: [{ date: '2027-06-07', visits: [{ attractionId: 'museum', start: '09:00' }] }],
  })
})

test('opens a saved itinerary and saves a new revision as a marked PUT', async (context) => {
  const violations = [{ code: 'DAY_LIMIT' }]
  const fetch = context.mock.method(globalThis, 'fetch', async (url, options) =>
    Response.json(options.method === 'PUT' ? { revision: 4, violations } : { tripId: 12, revision: 3 }))
  assert.deepEqual(await openItinerary(12), { tripId: 12, revision: 3 })
  assert.deepEqual(await saveItinerary(12, 3, days), { revision: 4, violations })
  const [path, options] = fetch.mock.calls[1].arguments
  assert.equal(path, '/api/trips/12/itinerary')
  assert.equal(options.method, 'PUT')
  assert.equal(options.headers['X-TravelMate-Request'], '1')
  assert.equal(JSON.parse(options.body).revision, 3)
})

test('keeps HTTP and malformed response failures separate from a feasible result', async (context) => {
  const fetch = context.mock.method(globalThis, 'fetch', async () =>
    Response.json({ message: 'Invalid input' }, { status: 400 }))

  await assert.rejects(checkItinerary(12, 2, days), (error) =>
    error instanceof ApiError && error.status === 400 && error.message === 'Invalid input')
  fetch.mock.mockImplementation(async () => Response.json({}))
  await assert.rejects(checkItinerary(12, 2, days), /Invalid itinerary response/)
})

test('posts ranked attractions to US-07 generate endpoint and returns scheduled days', async (context) => {
  const fixture = { trip: { budgetVnd: 100000 } }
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

test('posts revision to US-10 confirm endpoint with request header', async (context) => {
  const confirmed = { revision: 5, status: 'CONFIRMED', violations: [] }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(confirmed))

  assert.deepEqual(await confirmItinerary(12, 4), confirmed)
  const [[path, options]] = fetch.mock.calls.map(({ arguments: args }) => args)
  assert.equal(path, '/api/trips/12/itinerary/confirm')
  assert.equal(options.method, 'POST')
  assert.equal(options.headers['X-TravelMate-Request'], '1')
  assert.deepEqual(JSON.parse(options.body), { revision: 4 })
})

test('requests a preview using the saved revision and replaces only by a separate marked request', async (context) => {
  const plan = { days, canConfirm: true }
  const updated = { revision: 5, status: 'DRAFT', violations: [] }
  const fetch = context.mock.method(globalThis, 'fetch', async (_url, options) =>
    Response.json(options.method === 'POST' ? plan : updated))

  assert.deepEqual(await previewItinerary(12, 4), plan)
  assert.equal(fetch.mock.callCount(), 1)
  const [previewPath, previewOptions] = fetch.mock.calls[0].arguments
  assert.equal(previewPath, '/api/trips/12/itinerary/preview')
  assert.equal(previewOptions.method, 'POST')
  assert.deepEqual(JSON.parse(previewOptions.body), { revision: 4 })

  assert.deepEqual(await replaceItinerary(12, 4, days), updated)
  const [replacePath, replaceOptions] = fetch.mock.calls[1].arguments
  assert.equal(replacePath, '/api/trips/12/itinerary/replace')
  assert.equal(replaceOptions.method, 'PUT')
  assert.equal(replaceOptions.headers['X-TravelMate-Request'], '1')
  assert.deepEqual(JSON.parse(replaceOptions.body), {
    revision: 4,
    plan: [{ date: '2027-06-07', visits: [{ attractionId: 'museum', start: '09:00' }] }],
  })
})

test('returns empty previews and propagates generation or stale-revision failures', async (context) => {
  const empty = { days: [{ date: '2027-06-07', visits: [] }], empty: true, canConfirm: false }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(empty))
  assert.deepEqual(await previewItinerary(12, 4), empty)
  fetch.mock.mockImplementation(async () => Response.json({}, { status: 500 }))
  await assert.rejects(previewItinerary(12, 4), { status: 500 })
  fetch.mock.mockImplementation(async () => Response.json({ code: 'STALE_ITINERARY' }, { status: 409 }))
  await assert.rejects(replaceItinerary(12, 4, days), { status: 409, code: 'STALE_ITINERARY' })
})
