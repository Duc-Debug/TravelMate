import assert from 'node:assert/strict'
import { test } from 'node:test'
import { getClosures, setClosure } from './catalogApi.js'
import { describeViolation } from '../../planner/model/itineraryWarnings.js'

test('loads, adds and removes a calendar date without timezone conversion', async context => {
  const dates = ['2027-06-02']
  const fetch = context.mock.method(globalThis, 'fetch', async (path, options) => {
    assert.equal(path, '/api/attractions/museum/closures')
    if (!options.body) return Response.json(dates)
    assert.equal(options.method, 'PUT')
    assert.equal(options.headers['X-TravelMate-Request'], '1')
    const { date, closed } = JSON.parse(options.body)
    assert.equal(date, dates[0])
    return Response.json(closed ? dates : [])
  })
  assert.deepEqual(await getClosures('museum'), dates)
  assert.deepEqual(await setClosure('museum', dates[0], true), dates)
  assert.deepEqual(await setClosure('museum', dates[0], false), [])
  assert.equal(fetch.mock.callCount(), 3)
})

test('keeps a permission error and names the affected attraction in saved plans', async context => {
  context.mock.method(globalThis, 'fetch', async () => Response.json({ code: 'FORBIDDEN' }, { status: 403 }))
  await assert.rejects(setClosure('museum', '2027-06-02', true), { status: 403 })
  const warning = describeViolation({ code: 'OPENING_HOURS', attractionId: 'museum' }, { museum: 'Bảo tàng' })
  assert.match(warning, /Bảo tàng.*ngoài giờ mở cửa/)
})
