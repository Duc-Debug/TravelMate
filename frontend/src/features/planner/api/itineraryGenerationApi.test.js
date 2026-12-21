import assert from 'node:assert/strict'
import { test } from 'node:test'
import { ApiError } from '../../../shared/api/httpClient.js'
import { generateSavedItinerary } from './itineraryGenerationApi.js'

test('requests a generated plan for the chosen saved trip and preserves confirmation eligibility', async context => {
  const emptyPlan = { days: [{ date: '2027-06-07', visits: [] }], violations: [], canConfirm: false }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(emptyPlan))
  const signal = new AbortController().signal

  assert.deepEqual(await generateSavedItinerary(42, signal), emptyPlan)
  assert.deepEqual(fetch.mock.calls[0].arguments, ['/api/trip-requirements/42/itinerary/generate', { method: 'POST', signal }])
})

test('reports expired sessions and rejects malformed generation responses', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({}, { status: 401 }))
  await assert.rejects(generateSavedItinerary(42), error => error instanceof ApiError && error.status === 401)
  fetch.mock.mockImplementation(async () => Response.json({ days: [], violations: [] }))
  await assert.rejects(generateSavedItinerary(42), /Invalid itinerary generation response/)
})
