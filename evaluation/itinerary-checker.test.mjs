import assert from 'node:assert/strict'
import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { test } from 'node:test'
import { buildBaseline } from './baseline.mjs'
import { generateFixtures, loadFixtures } from './fixtures.mjs'
import { checkItinerary, isFeasible } from './itinerary-checker.mjs'

const date = '2027-06-07'
const nextDate = '2027-06-08'
const windows = { [date]: [['08:00', '11:00']], [nextDate]: [['08:00', '11:00']] }
const fixture = {
  trip: {
    startPointId: 'origin',
    budgetVnd: 90000,
    days: [{ date, start: '08:00', end: '11:00' }, { date: nextDate, start: '08:00', end: '11:00' }],
  },
  attractions: [
    { id: 'A', active: true, visitMinutes: 60, feeVnd: 50000, openingWindowsByDate: windows },
    { id: 'B', active: true, visitMinutes: 45, feeVnd: 40000, openingWindowsByDate: windows },
  ],
  travelLegs: [
    { from: 'origin', to: 'A', minutes: 0 },
    { from: 'origin', to: 'B', minutes: 0 },
    { from: 'A', to: 'B', minutes: 15 },
  ],
}

test('accepts exact closing, daily limit and trip budget boundaries', () => {
  const visits = [{ attractionId: 'A', start: '09:00' }, { attractionId: 'B', start: '10:15' }]
  assert.deepEqual(checkItinerary(fixture, [{ date, visits }]), [])
})

test('reports opening, daily time and budget violations at the correct scope', () => {
  const overBudget = { ...fixture, trip: { ...fixture.trip, budgetVnd: 89999 } }
  const visits = [{ attractionId: 'A', start: '09:00' }, { attractionId: 'B', start: '10:16' }]
  assert.deepEqual(checkItinerary(overBudget, [{ date, visits }]), [
    { code: 'OPENING_HOURS', date, attractionId: 'B', visit: 2 },
    { code: 'DAY_LIMIT', date },
    { code: 'BUDGET', amountOverVnd: 1 },
  ])
})

test('reports a repeated attraction and a missing directed leg', () => {
  const input = { ...fixture, trip: { ...fixture.trip, budgetVnd: 200000 } }
  const plan = [{ date, attractionIds: ['A', 'B', 'A'] }]
  assert.deepEqual(checkItinerary(input, plan), [
    { code: 'DUPLICATE_VISIT', date, attractionId: 'A', visit: 3 },
    { code: 'MISSING_TRAVEL_LEG', date, attractionId: 'A', visit: 3, from: 'B', to: 'A' },
  ])
})

test('reports exactly ten minutes missing for the A to B leg', () => {
  const visits = [{ attractionId: 'A', start: '09:00' }, { attractionId: 'B', start: '10:05' }]
  assert.deepEqual(checkItinerary(fixture, [{ date, visits }]), [
    { code: 'INSUFFICIENT_TRAVEL_TIME', date, attractionId: 'B', visit: 2, from: 'A', to: 'B', minutesShort: 10 },
  ])
})

test('keeps the budget and duplicate checks across days', () => {
  const plan = [{ date, attractionIds: ['A'] }, { date: nextDate, attractionIds: ['A'] }]
  assert.deepEqual(checkItinerary(fixture, plan), [
    { code: 'DUPLICATE_VISIT', date: nextDate, attractionId: 'A', visit: 1 },
    { code: 'BUDGET', amountOverVnd: 10000 },
  ])
})

test('baseline uses the same checker to reject the closed window in SC-01', t => {
  const directory = mkdtempSync(join(tmpdir(), 'travelmate-checker-'))
  t.after(() => rmSync(directory, { recursive: true, force: true }))
  generateFixtures(directory)
  const cases = loadFixtures(directory)
  const earlyClose = cases.find(item => item.scenarioId === 'SC-01')
  const activePair = cases.find(item => item.scenarioId === 'SC-05')
  assert.deepEqual(buildBaseline(earlyClose, ['A', 'B'], isFeasible), [{ date, attractionIds: ['A'] }])
  assert.equal(isFeasible(earlyClose, [{ date, attractionIds: ['B', 'A'] }]), true)
  assert.deepEqual(buildBaseline(activePair, ['C', 'A', 'B'], isFeasible), [{ date, attractionIds: ['A', 'B'] }])
})
