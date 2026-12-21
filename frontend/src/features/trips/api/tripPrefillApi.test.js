import assert from 'node:assert/strict'
import { test } from 'node:test'
import { prefillTripRequirements } from './tripPrefillApi.js'

test('requests a proposal without posting to the create trip endpoint', async context => {
  const proposal = { cityId: 'hue', budgetVnd: 800000, days: [], interests: [], issues: { startDate: 'Chưa có ngày' } }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(proposal))
  const signal = new AbortController().signal
  assert.deepEqual(await prefillTripRequirements('Đi Huế với 800 nghìn', signal), proposal)
  const [[path, request]] = fetch.mock.calls.map(call => call.arguments)
  assert.equal(path, '/api/trip-requirements/prefill')
  assert.equal(request.method, 'POST')
  assert.equal(request.headers['X-TravelMate-Request'], '1')
  assert.equal(request.signal, signal)
  assert.deepEqual(JSON.parse(request.body), { description: 'Đi Huế với 800 nghìn' })
})

test('rejects malformed proposal and propagates API errors', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json({ cityId: 'hue' }))
  await assert.rejects(prefillTripRequirements('Đi Huế'), /Dữ liệu AI không hợp lệ/)
  fetch.mock.mockImplementation(async () => Response.json({ message: 'Không thể phân tích' }, { status: 504 }))
  await assert.rejects(prefillTripRequirements('Đi Huế'), error => error.status === 504 && error.message === 'Không thể phân tích')
})
