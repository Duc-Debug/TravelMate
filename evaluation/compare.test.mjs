import assert from 'node:assert/strict'
import { mkdtempSync, rmSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import test from 'node:test'
import {
  compareScenarioPairs,
  computePreferenceCoverage,
  computeTravelMinutes,
  deduplicateViolations,
  evaluateMethodResult,
  formatComparisonMarkdown,
} from './compare.mjs'
import { generateFixtures, loadFixtures } from './fixtures.mjs'
import { rankAttractions } from './ranking.mjs'
import { createTravelMatePlanner } from './travelmate-planner.mjs'

function sampleFixture(overrides = {}) {
  return {
    fixtureVersion: 1,
    scenarioId: 'SC-TEST',
    trip: {
      startPointId: 'origin',
      budgetVnd: 200000,
      interests: { culture: 5, beach: 4 },
      days: [{ date: '2027-06-07', start: '08:00', end: '17:00' }],
    },
    attractions: [
      { id: 'A', interest: 'culture', active: true, feeVnd: 50000, visitMinutes: 60 },
      { id: 'B', interest: 'beach', active: true, feeVnd: 40000, visitMinutes: 60 },
      { id: 'C', interest: 'culture', active: true, feeVnd: 60000, visitMinutes: 60 },
      { id: 'D', interest: 'nature', active: true, feeVnd: 30000, visitMinutes: 60 },
      { id: 'E', interest: 'culture', active: false, feeVnd: 10000, visitMinutes: 60 },
    ],
    travelLegs: [
      { from: 'origin', to: 'A', minutes: 15 },
      { from: 'A', to: 'C', minutes: 20 },
      { from: 'origin', to: 'B', minutes: 15 },
      { from: 'B', to: 'A', minutes: 10 },
    ],
    ...overrides,
  }
}

test('rankAttractions sorts by matched weight DESC, feeVnd ASC, id ASC and filters inactive/over-budget', () => {
  const fixture = sampleFixture({
    trip: {
      startPointId: 'origin',
      budgetVnd: 55000,
      interests: { culture: 5, beach: 5 },
      days: [{ date: '2027-06-07', start: '08:00', end: '17:00' }],
    },
  })

  // E is inactive, C (60000) exceeds budget (55000).
  // B (score 5, fee 40000) < A (score 5, fee 50000) < D (score 0, fee 30000)
  assert.deepEqual(rankAttractions(fixture), ['B', 'A', 'D'])
})

test('computePreferenceCoverage counts each selected interest category once (US-11 AC4)', () => {
  const fixture = sampleFixture()
  const twoCulturalVisits = [{ date: '2027-06-07', attractionIds: ['A', 'C'] }]
  assert.equal(computePreferenceCoverage(fixture, twoCulturalVisits), 0.5)

  const bothSelected = [{ date: '2027-06-07', attractionIds: ['B', 'A'] }]
  assert.equal(computePreferenceCoverage(fixture, bothSelected), 1)
})

test('evaluateMethodResult marks empty itinerary with 0% coverage, 0 violations, not feasible (US-11 AC2)', () => {
  const fixture = sampleFixture()
  const emptyPlan = [{ date: '2027-06-07', attractionIds: [] }]
  const result = evaluateMethodResult(fixture, emptyPlan, [])

  assert.equal(result.empty, true)
  assert.equal(result.feasible, false)
  assert.equal(result.visitCount, 0)
  assert.equal(result.travelMinutes, 0)
  assert.equal(result.preferenceCoverage, 0)
  assert.equal(result.violationCount, 0)
})

test('computeTravelMinutes sums directional legs from origin and between visits', () => {
  const fixture = sampleFixture()
  const plan = [{ date: '2027-06-07', attractionIds: ['B', 'A'] }]
  assert.equal(computeTravelMinutes(fixture, plan), 25)
})

test('deduplicateViolations counts each (code, target) pair once per BR-22', () => {
  const { unique, byType } = deduplicateViolations([
    { code: 'OPENING_HOURS', date: '2027-06-07', visit: 1, attractionId: 'A' },
    { code: 'OPENING_HOURS', date: '2027-06-07', visit: 1, attractionId: 'A' },
    { code: 'BUDGET_EXCEEDED', amountOverVnd: 1000 },
  ])
  assert.equal(unique.length, 2)
  assert.deepEqual(byType, { OPENING_HOURS: 1, BUDGET_EXCEEDED: 1 })
})

test('compareScenarioPairs reports missing scenario ID and marks comparison incomplete (US-11 AC3)', () => {
  const dir = mkdtempSync(join(tmpdir(), 'travelmate-us11-'))
  try {
    generateFixtures(dir)
    const fixtures = loadFixtures(dir)
    const blById = {}
    const tmById = {}

    for (const fixture of fixtures) {
      const emptyPlan = fixture.trip.days.map(({ date }) => ({ date, attractionIds: [] }))
      if (fixture.scenarioId !== 'SC-20') {
        blById[fixture.scenarioId] = evaluateMethodResult(fixture, emptyPlan, [])
      }
      tmById[fixture.scenarioId] = evaluateMethodResult(fixture, emptyPlan, [])
    }

    const report = compareScenarioPairs(fixtures, blById, tmById)
    assert.equal(report.complete, false)
    assert.equal(report.expectedPairs, 20)
    assert.equal(report.completedPairs, 19)
    assert.deepEqual(report.missingScenarios, [{ scenarioId: 'SC-20', missingMethods: ['BL'] }])

    const markdown = formatComparisonMarkdown(report)
    assert.match(markdown, /INCOMPLETE/)
    assert.match(markdown, /SC-20 \(thiếu BL\)/)
  } finally {
    rmSync(dir, { recursive: true, force: true })
  }
})

test('createTravelMatePlanner sends fixture + rankedAttractionIds and normalizes days', async () => {
  let capturedUrl = ''
  let capturedBody = null
  const mockFetcher = async (url, init) => {
    capturedUrl = String(url)
    capturedBody = JSON.parse(init.body)
    return {
      ok: true,
      async json() {
        return {
          days: [{ date: '2027-06-07', visits: [{ attractionId: 'B' }, { attractionId: 'A' }] }],
          feasible: true,
          empty: false,
        }
      },
    }
  }

  const planner = createTravelMatePlanner('http://localhost:8080', mockFetcher)
  const fixture = sampleFixture()
  const { plan } = await planner.generatePlan(fixture, ['A', 'B'])

  assert.equal(capturedUrl, 'http://localhost:8080/api/itineraries/generate')
  assert.deepEqual(capturedBody.rankedAttractionIds, ['A', 'B'])
  assert.deepEqual(plan, [{ date: '2027-06-07', attractionIds: ['B', 'A'] }])
})
