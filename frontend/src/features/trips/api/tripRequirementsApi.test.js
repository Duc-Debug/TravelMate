import assert from 'node:assert/strict'
import { test } from 'node:test'
import { ApiError } from '../../../shared/api/httpClient.js'
import { createTripRequirements, getTripRequirements, getTripOptions, updateTripRequirements } from './tripRequirementsApi.js'

const requirements = {
  cityId: 'hue',
  startDate: '2027-06-01',
  endDate: '2027-06-02',
  budgetVnd: 0,
  days: [
    { date: '2027-06-01', departurePointId: 'hue-station', startTime: '08:00', endTime: '12:00' },
    { date: '2027-06-02', departurePointId: 'hue-south-terminal', startTime: '09:00', endTime: '15:00' },
  ],
  interests: { culture: 5 },
}

test('sends all daily requirements with zero budget and opens the saved trip by ID', async context => {
  const saved = { id: 12, ...requirements }
  const fetch = context.mock.method(globalThis, 'fetch', async path =>
    path === '/api/trip-requirements' ? Response.json({ id: 12 }, { status: 201 }) : Response.json(saved))

  const created = await createTripRequirements(requirements)
  assert.deepEqual(await getTripRequirements(created.id), saved)
  const [[createPath, createOptions], [detailsPath]] = fetch.mock.calls.map(call => call.arguments)
  assert.equal(createPath, '/api/trip-requirements')
  assert.equal(createOptions.method, 'POST')
  assert.equal(createOptions.headers['X-TravelMate-Request'], '1')
  assert.deepEqual(JSON.parse(createOptions.body), requirements)
  assert.equal(detailsPath, '/api/trip-requirements/12')
})

test('preserves exact field errors and the submitted values after an invalid request', async context => {
  const invalid = { ...requirements, budgetVnd: -1 }
  const fields = { budgetVnd: 'Nhập ngân sách từ 0 đồng trở lên.', 'days[0].departurePointId': 'Chọn điểm xuất phát.' }
  context.mock.method(globalThis, 'fetch', async () => Response.json({ fields }, { status: 400 }))

  await assert.rejects(createTripRequirements(invalid), error => {
    assert.ok(error instanceof ApiError)
    assert.equal(error.status, 400)
    assert.deepEqual(error.fields, fields)
    return true
  })
  assert.deepEqual(invalid, { ...requirements, budgetVnd: -1 })
})

test('returns departure points grouped by configured city', async context => {
  const options = { cities: [
    { id: 'hue', departurePoints: [{ id: 'hue-station' }] },
    { id: 'danang', departurePoints: [{ id: 'da-nang-station' }] },
  ], interests: [{ id: 'culture' }] }
  const fetch = context.mock.method(globalThis, 'fetch', async () => Response.json(options))

  assert.deepEqual(await getTripOptions(), options)
  assert.equal(fetch.mock.calls[0].arguments[0], '/api/trip-requirements/options')
})

test('requires explicit consent after the server reports removed visits', async context => {
  const fetch = context.mock.method(globalThis, 'fetch', async (_path, options) => {
    const body = JSON.parse(options.body)
    return body.allowVisitRemoval
      ? Response.json({ trip: { id: 12, itineraryRevision: 8 }, violations: [] })
      : Response.json({ code: 'VISITS_WOULD_BE_REMOVED', message: 'Xóa 1 lượt' }, { status: 409 })
  })

  await assert.rejects(updateTripRequirements(12, 7, requirements), { code: 'VISITS_WOULD_BE_REMOVED' })
  const saved = await updateTripRequirements(12, 7, requirements, true)
  assert.equal(saved.trip.itineraryRevision, 8)
  const [url, options] = fetch.mock.calls[1].arguments
  assert.equal(url, '/api/trip-requirements/12')
  assert.equal(options.method, 'PUT')
  assert.equal(options.headers['X-TravelMate-Request'], '1')
  assert.deepEqual(JSON.parse(options.body), { revision: 7, requirements, allowVisitRemoval: true })
})
