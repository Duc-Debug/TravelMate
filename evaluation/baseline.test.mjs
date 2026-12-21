import assert from 'node:assert/strict'
import { test } from 'node:test'
import { buildBaseline } from './baseline.mjs'

const days = [{ date: '2027-06-07' }, { date: '2027-06-08' }]
const fixture = { trip: { days } }

test('appends attractions in rank order to the first feasible day', () => {
  const proposals = []
  const plan = buildBaseline(fixture, ['B', 'A', 'C'], (input, days) => {
    assert.equal(input, fixture)
    proposals.push(days.map(day => [...day.attractionIds]))
    return days.every(day => day.attractionIds.length <= 2)
  })

  assert.deepEqual(proposals, [
    [['B'], []],
    [['B', 'A'], []],
    [['B', 'A', 'C'], []],
    [['B', 'A'], ['C']],
  ])
  assert.deepEqual(plan, [
    { date: '2027-06-07', attractionIds: ['B', 'A'] },
    { date: '2027-06-08', attractionIds: ['C'] },
  ])
})

test('skips an infeasible attraction without reordering accepted visits', () => {
  const plan = buildBaseline(fixture, ['A', 'B', 'C'], (_, days) =>
    days.every(day => !day.attractionIds.includes('B')))

  assert.deepEqual(plan.map(day => day.attractionIds), [['A', 'C'], []])
})

test('checks the whole trip against a shared budget', () => {
  const input = { trip: { days, budgetVnd: 100000 }, fees: { A: 60000, B: 25000, C: 20000 } }
  const plan = buildBaseline(input, ['A', 'B', 'C'], (fixture, days) => {
    const total = days.flatMap(day => day.attractionIds).reduce((sum, id) => sum + fixture.fees[id], 0)
    return days.every(day => day.attractionIds.length <= 1) && total <= fixture.trip.budgetVnd
  })
  assert.deepEqual(plan.map(day => day.attractionIds), [['A'], ['B']])
})

test('never inserts before an accepted visit and preserves empty days', () => {
  const singleDay = { trip: { days: [days[0]] } }
  const plansChecked = []
  const plan = buildBaseline(singleDay, ['A', 'B'], (_, days) => {
    const order = days[0].attractionIds.join('')
    plansChecked.push(order)
    return order !== 'AB'
  })
  assert.deepEqual(plansChecked, ['A', 'AB'])
  assert.deepEqual(plan[0].attractionIds, ['A'])
  assert.deepEqual(buildBaseline(fixture, ['A'], () => false).map(day => day.attractionIds), [[], []])
})
