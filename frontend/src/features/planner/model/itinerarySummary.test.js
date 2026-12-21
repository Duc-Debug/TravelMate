import assert from 'node:assert/strict'
import test from 'node:test'
import {
  COST_SCOPE_NOTE,
  findTravelMinutes,
  parseTimeToMinutes,
  summarizeItinerary,
} from './itinerarySummary.js'

const firstDay = '2027-06-07'
const secondDay = '2027-06-08'

function createAcFixture(budgetVnd) {
  return {
    trip: {
      startPointId: 'hotel',
      budgetVnd,
    },
    attractions: [
      { id: 'A', visitMinutes: 45, feeVnd: 30000 },
      { id: 'B', visitMinutes: 45, feeVnd: 50000 },
      { id: 'FREE', visitMinutes: 30, feeVnd: 0 },
    ],
    travelLegs: [
      { from: 'hotel', to: 'A', minutes: 10 },
      { from: 'A', to: 'B', minutes: 10 },
      { from: 'hotel', to: 'B', minutes: 15 },
      { from: 'B', to: 'A', minutes: 20 },
      { from: 'hotel', to: 'FREE', minutes: 0 },
    ],
  }
}

test('parseTimeToMinutes parses valid HH:mm and rejects invalid strings', () => {
  assert.equal(parseTimeToMinutes('00:00'), 0)
  assert.equal(parseTimeToMinutes('09:30'), 570)
  assert.equal(parseTimeToMinutes('23:59'), 1439)
  assert.equal(parseTimeToMinutes('24:00'), null)
  assert.equal(parseTimeToMinutes('09:60'), null)
  assert.equal(parseTimeToMinutes('9:00'), null)
  assert.equal(parseTimeToMinutes(''), null)
})

test('findTravelMinutes distinguishes 0-minute legs from missing directed legs', () => {
  const legs = [
    { from: 'hotel', to: 'FREE', minutes: 0 },
    { from: 'A', to: 'B', minutes: 15 },
  ]
  assert.equal(findTravelMinutes(legs, 'hotel', 'FREE'), 0)
  assert.equal(findTravelMinutes(legs, 'FREE', 'hotel'), null)
  assert.equal(findTravelMinutes(legs, 'B', 'A'), null)
})

test('US-09-AC1: summarizes daily visit count, travel, wait, visit minutes, and remaining budget', () => {
  const fixture = createAcFixture(100000)
  const days = [
    {
      date: firstDay,
      start: '08:00',
      end: '17:00',
      visits: [
        { key: '1', attractionId: 'A', start: '08:15' },
        { key: '2', attractionId: 'B', start: '09:15' },
      ],
    },
    {
      date: secondDay,
      start: '08:00',
      end: '17:00',
      visits: [],
    },
  ]

  const result = summarizeItinerary(fixture, days)

  assert.deepEqual(result.days[0], {
    date: firstDay,
    visitCount: 2,
    travelMinutes: 20,
    waitingMinutes: 10,
    visitMinutes: 90,
    totalCostVnd: 80000,
    missingTravelLegs: 0,
    hasIncompleteTime: false,
  })
  assert.deepEqual(result.days[1], {
    date: secondDay,
    visitCount: 0,
    travelMinutes: 0,
    waitingMinutes: 0,
    visitMinutes: 0,
    totalCostVnd: 0,
    missingTravelLegs: 0,
    hasIncompleteTime: false,
  })
  assert.equal(result.trip.totalCostVnd, 80000)
  assert.equal(result.trip.remainingBudgetVnd, 20000)
  assert.equal(result.trip.overBudgetVnd, 0)
  assert.equal(result.trip.isOverBudget, false)
})

test('US-09-AC2: reports over-budget amount and clarifies cost scope as attraction fees only', () => {
  const fixture = createAcFixture(70000)
  const days = [
    {
      date: firstDay,
      start: '08:00',
      end: '17:00',
      visits: [
        { key: '1', attractionId: 'A', start: '08:15' },
        { key: '2', attractionId: 'B', start: '09:15' },
      ],
    },
  ]

  const result = summarizeItinerary(fixture, days)

  assert.equal(result.trip.totalCostVnd, 80000)
  assert.equal(result.trip.budgetVnd, 70000)
  assert.equal(result.trip.remainingBudgetVnd, -10000)
  assert.equal(result.trip.overBudgetVnd, 10000)
  assert.equal(result.trip.isOverBudget, true)
  assert.equal(result.trip.costScopeNote, COST_SCOPE_NOTE)
  assert.match(result.trip.costScopeNote, /phí tham quan/i)
})

test('treats exact budget and zero budget with free visits as within budget', () => {
  const exact = summarizeItinerary(createAcFixture(80000), [
    {
      date: firstDay,
      start: '08:00',
      end: '17:00',
      visits: [
        { key: '1', attractionId: 'A', start: '08:15' },
        { key: '2', attractionId: 'B', start: '09:15' },
      ],
    },
  ])
  assert.equal(exact.trip.remainingBudgetVnd, 0)
  assert.equal(exact.trip.overBudgetVnd, 0)
  assert.equal(exact.trip.isOverBudget, false)

  const freeTrip = summarizeItinerary(createAcFixture(0), [
    {
      date: firstDay,
      start: '08:00',
      end: '17:00',
      visits: [{ key: '1', attractionId: 'FREE', start: '08:00' }],
    },
  ])
  assert.equal(freeTrip.trip.totalCostVnd, 0)
  assert.equal(freeTrip.trip.totalTravelMinutes, 0)
  assert.equal(freeTrip.trip.totalWaitingMinutes, 0)
  assert.equal(freeTrip.trip.missingTravelLegs, 0)
  assert.equal(freeTrip.trip.isOverBudget, false)
})

test('sums costs across multiple days and updates when visit order changes', () => {
  const fixture = createAcFixture(100000)
  const reordered = summarizeItinerary(fixture, [
    {
      date: firstDay,
      start: '08:00',
      end: '17:00',
      visits: [{ key: '1', attractionId: 'B', start: '08:20' }],
    },
    {
      date: secondDay,
      start: '08:00',
      end: '17:00',
      visits: [{ key: '2', attractionId: 'A', start: '08:10' }],
    },
  ])

  assert.equal(reordered.days[0].travelMinutes, 15)
  assert.equal(reordered.days[0].waitingMinutes, 5)
  assert.equal(reordered.days[1].travelMinutes, 10)
  assert.equal(reordered.days[1].waitingMinutes, 0)
  assert.equal(
    reordered.trip.totalCostVnd,
    reordered.days[0].totalCostVnd + reordered.days[1].totalCostVnd,
  )
  assert.equal(reordered.trip.totalCostVnd, 80000)
})

test('tracks missing travel legs and incomplete visit times without producing NaN', () => {
  const fixture = createAcFixture(100000)
  const result = summarizeItinerary(fixture, [
    {
      date: firstDay,
      start: '08:00',
      end: '17:00',
      visits: [
        { key: '1', attractionId: 'FREE', start: '' },
        { key: '2', attractionId: 'A', start: '09:00' },
      ],
    },
  ])

  assert.equal(result.days[0].hasIncompleteTime, true)
  assert.equal(result.days[0].missingTravelLegs, 1)
  assert.equal(result.days[0].travelMinutes, 0)
  assert.equal(Number.isNaN(result.days[0].waitingMinutes), false)
  assert.equal(result.trip.hasIncompleteTime, true)
  assert.equal(result.trip.missingTravelLegs, 1)
})
