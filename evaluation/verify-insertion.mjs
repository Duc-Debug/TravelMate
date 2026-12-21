import assert from 'node:assert/strict'
import { resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { buildBaseline } from './baseline.mjs'
import { loadFixtures } from './fixtures.mjs'
import { createItineraryChecker } from './itinerary-checker.mjs'

function rankFixture(fixture) {
  const { budgetVnd, interests } = fixture.trip
  return fixture.attractions.filter(point => point.active && point.feeVnd <= budgetVnd)
    .sort((a, b) => (interests[b.interest] ?? 0) - (interests[a.interest] ?? 0)
      || a.feeVnd - b.feeVnd || a.id.localeCompare(b.id)).map(point => point.id)
}

export async function verifyInsertion(baseUrl, fixtures) {
  const checker = createItineraryChecker(baseUrl)
  const endpoint = new URL('/api/itineraries/generate', baseUrl)
  for (const fixture of fixtures) {
    const rankedAttractionIds = rankFixture(fixture)
    const response = await fetch(endpoint, {
      method: 'POST', headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ fixture, rankedAttractionIds }), signal: AbortSignal.timeout(10000),
    })
    assert.equal(response.status, 200, fixture.scenarioId)
    const result = await response.json()
    const plan = result.days.map(day => ({ date: day.date,
      visits: day.visits.map(({ attractionId, start }) => ({ attractionId, start })) }))
    const visits = result.days.flatMap(day => day.visits)
    assert.deepEqual(result.violations, [], fixture.scenarioId)
    assert.deepEqual(await checker.checkItinerary(fixture, plan), [], fixture.scenarioId)
    assert.deepEqual(result.days.map(day => day.date), fixture.trip.days.map(day => day.date), fixture.scenarioId)
    assert.equal(new Set(visits.map(visit => visit.attractionId)).size, visits.length, fixture.scenarioId)
    assert.equal(result.totalFeeVnd, visits.reduce((total, visit) => total + visit.feeVnd, 0), fixture.scenarioId)
    assert.ok(result.totalFeeVnd <= fixture.trip.budgetVnd, fixture.scenarioId)
    assert.equal(result.canConfirm, visits.length > 0, fixture.scenarioId)
    if (fixture.scenarioId === 'SC-01') {
      const baseline = await buildBaseline(fixture, rankedAttractionIds, checker.isFeasible)
      assert.deepEqual(baseline[0].attractionIds, ['A'])
      assert.deepEqual(visits.map(visit => visit.attractionId), ['B', 'A'])
    }
    if (fixture.scenarioId === 'SC-20') assert.equal(visits.length, 0)
    console.log(`${fixture.scenarioId}: ${visits.length} visits, 0 violations`)
  }
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  const [baseUrl, directory] = process.argv.slice(2)
  if (!baseUrl || !directory) throw new Error('Usage: node evaluation/verify-insertion.mjs <base-url> <fixture-directory>')
  await verifyInsertion(baseUrl, loadFixtures(directory))
}
