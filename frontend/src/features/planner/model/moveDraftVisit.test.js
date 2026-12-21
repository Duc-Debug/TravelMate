import assert from 'node:assert/strict'
import { test } from 'node:test'
import { summarizeItinerary } from './itinerarySummary.js'
import { moveDraftVisit } from './moveDraftVisit.js'

const first = '2027-06-05'
const second = '2027-06-06'
const museum = { key: 'museum', attractionId: 'M', start: '10:00' }
const market = { key: 'market', attractionId: 'A', start: '09:00' }
const days = [
  { date: first, start: '09:00', startPointId: 'hotel', visits: [museum] },
  { date: second, start: '08:30', startPointId: 'station', visits: [market] },
]

test('moves a visit once, keeps its start time and appends it after the existing destination visits', () => {
  const moved = moveDraftVisit(days, first, museum.key, second)
  assert.deepEqual(moved[0].visits, [])
  assert.deepEqual(moved[1].visits, [market, museum])
  assert.deepEqual(days[0].visits, [museum])
  assert.deepEqual(days[1].visits, [market])
})

test('recalculates both day totals using the new start point and directed legs', () => {
  const moved = moveDraftVisit(days, first, museum.key, second)
  const fixture = {
    trip: { budgetVnd: 100000 },
    attractions: [{ id: 'M', feeVnd: 50000, visitMinutes: 60 }, { id: 'A', feeVnd: 0, visitMinutes: 30 }],
    travelLegs: [{ from: 'hotel', to: 'M', minutes: 15 }, { from: 'station', to: 'A', minutes: 5 },
      { from: 'A', to: 'M', minutes: 10 }],
  }
  const summary = summarizeItinerary(fixture, moved)
  assert.deepEqual(summary.days.map(({ visitCount, travelMinutes, visitMinutes, totalCostVnd }) =>
    [visitCount, travelMinutes, visitMinutes, totalCostVnd]), [[0, 0, 0, 0], [2, 15, 90, 50000]])
  assert.equal(summary.trip.totalCostVnd, 50000)
})

test('ignores same-day moves, unknown visits and dates outside the trip', () => {
  assert.equal(moveDraftVisit(days, first, museum.key, first), days)
  assert.equal(moveDraftVisit(days, first, 'unknown', second), days)
  assert.equal(moveDraftVisit(days, first, museum.key, '2027-06-07'), days)
})

test('clears timing metadata that refers to the old generated schedule', () => {
  const generated = [
    { ...days[0], visits: [{ ...museum, end: '11:00', legMinutes: 15, waitMinutes: 45 }] },
    { ...days[1], emptyReason: 'Không xếp được điểm', visits: [] },
  ]
  const [source, destination] = moveDraftVisit(generated, first, museum.key, second)
  assert.deepEqual(source.visits, [])
  assert.deepEqual(destination.visits, [museum])
  assert.equal(destination.emptyReason, undefined)
})
