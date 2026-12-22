import { performance } from 'node:perf_hooks'
import { cpus, totalmem, release, platform } from 'node:os'
import { createHash } from 'node:crypto'
import { pathToFileURL } from 'node:url'
import { buildFixture } from './fixtures.mjs'
import { createTravelMatePlanner } from './travelmate-planner.mjs'

export function summarize(samples) {
  const withinLimit = samples.filter(({ ms, valid }) => valid && ms >= 0 && ms <= 3000).length
  return { withinLimit, passed: samples.length === 20 && withinLimit >= 19 }
}

async function measure(baseUrl) {
  const fixture = buildFixture('PERF-01', [100, 7, 3000000, 'V5 B4 T3 M2'])
  const ids = fixture.attractions.map(place => place.id)
  const planner = createTravelMatePlanner(baseUrl)
  const samples = []
  for (let run = -2; run <= 20; run++) {
    const start = performance.now()
    try {
      const { plan } = await planner.generatePlan(fixture, ids)
      const ms = performance.now() - start
      const visits = plan.flatMap(day => day.attractionIds)
      const valid = plan.length === 7 && plan.every((day, i) => day.date === fixture.trip.days[i].date)
        && visits.length > 0 && visits.every(id => ids.includes(id))
      samples.push({ run, ms, valid, visits: visits.length })
    } catch (error) {
      samples.push({ run, ms: performance.now() - start, valid: false, error: error.message })
    }
  }
  const runs = samples.slice(3)
  return {
    os: platform() + ' ' + release(), cpu: cpus()[0].model, ramBytes: totalmem(), node: process.version,
    baseUrl, attractions: ids.length, days: fixture.trip.days.length,
    sha256: createHash('sha256').update(JSON.stringify(fixture)).digest('hex'),
    warmup: samples.slice(0, 3), runs, ...summarize(runs),
  }
}

if (process.argv[1] && import.meta.url === pathToFileURL(process.argv[1]).href) {
  const report = await measure(process.argv[2] ?? 'http://localhost:8080')
  console.log(JSON.stringify(report, null, 2))
  if (!report.passed) process.exitCode = 1
}
