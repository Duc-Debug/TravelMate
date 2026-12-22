import { mkdirSync, mkdtempSync, rmSync, writeFileSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'
import { buildBaseline } from './baseline.mjs'
import { compareScenarioPairs, evaluateMethodResult, formatComparisonMarkdown } from './compare.mjs'
import { generateFixtures, loadFixtures } from './fixtures.mjs'
import { createItineraryChecker } from './itinerary-checker.mjs'
import { rankAttractions } from './ranking.mjs'
import { createTravelMatePlanner } from './travelmate-planner.mjs'

function parseArgs(argv) {
  const options = {
    baseUrl: 'http://localhost:8080',
    fixturesDir: null,
    outDir: null,
  }

  for (let i = 0; i < argv.length; i += 1) {
    const arg = argv[i]
    if (arg === '--base-url' && argv[i + 1]) {
      options.baseUrl = argv[++i]
    } else if (arg === '--fixtures' && argv[i + 1]) {
      options.fixturesDir = argv[++i]
    } else if (arg === '--out-dir' && argv[i + 1]) {
      options.outDir = argv[++i]
    }
  }

  return options
}

export async function runComparison({ baseUrl, fixturesDir, outDir }) {
  const tempFixtures = fixturesDir ? null : mkdtempSync(join(tmpdir(), 'travelmate-fixtures-'))
  const targetFixturesDir = fixturesDir ?? tempFixtures

  try {
    if (!fixturesDir) {
      generateFixtures(targetFixturesDir)
    }
    const fixtures = loadFixtures(targetFixturesDir)
    const checker = createItineraryChecker(baseUrl)
    const tmPlanner = createTravelMatePlanner(baseUrl)

    const baselineById = {}
    const travelMateById = {}

    for (const fixture of fixtures) {
      const rankedIds = rankAttractions(fixture)

      const blPlan = await buildBaseline(fixture, rankedIds, checker.isFeasible)
      const blViolations = await checker.checkItinerary(fixture, blPlan)
      baselineById[fixture.scenarioId] = evaluateMethodResult(fixture, blPlan, blViolations)

      const { plan: tmPlan } = await tmPlanner.generatePlan(fixture, rankedIds)
      const tmViolations = await checker.checkItinerary(fixture, tmPlan)
      travelMateById[fixture.scenarioId] = evaluateMethodResult(fixture, tmPlan, tmViolations)
    }

    const report = compareScenarioPairs(fixtures, baselineById, travelMateById)
    const markdown = formatComparisonMarkdown(report)

    if (outDir) {
      mkdirSync(outDir, { recursive: true })
      writeFileSync(join(outDir, 'comparison-report.json'), JSON.stringify(report, null, 2) + '\n', 'utf8')
      writeFileSync(join(outDir, 'comparison-report.md'), markdown + '\n', 'utf8')
    }

    return { report, markdown }
  } finally {
    if (tempFixtures) {
      rmSync(tempFixtures, { recursive: true, force: true })
    }
  }
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  try {
    const options = parseArgs(process.argv.slice(2))
    const { report, markdown } = await runComparison(options)
    console.log(markdown)
    if (!report.complete) {
      process.exitCode = 1
    }
  } catch (error) {
    console.error(error.message)
    process.exitCode = 1
  }
}
