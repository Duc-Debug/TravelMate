import assert from 'node:assert/strict'
import { spawnSync } from 'node:child_process'
import { mkdtempSync, readFileSync, readdirSync, rmSync, unlinkSync } from 'node:fs'
import { tmpdir } from 'node:os'
import { join } from 'node:path'
import { test } from 'node:test'
import { fileURLToPath } from 'node:url'
import { generateFixtures, loadFixtures } from './fixtures.mjs'

function fixtureDirectory(t) {
  const directory = mkdtempSync(join(tmpdir(), 'travelmate-fixtures-'))
  t.after(() => rmSync(directory, { recursive: true, force: true }))
  generateFixtures(directory)
  return directory
}

test('generating twice produces all 20 fixtures byte for byte', t => {
  const first = fixtureDirectory(t)
  const second = fixtureDirectory(t)
  const names = Array.from({ length: 20 }, (_, index) =>
    'SC-' + String(index + 1).padStart(2, '0') + '.json')
  assert.deepEqual(readdirSync(first).sort(), names)
  assert.deepEqual(readdirSync(second).sort(), names)
  for (const name of names) {
    assert.deepEqual(readFileSync(join(first, name)), readFileSync(join(second, name)))
  }
  assert.equal(loadFixtures(first).length, 20)
})

test('validation stops and reports the missing case', t => {
  const directory = fixtureDirectory(t)
  unlinkSync(join(directory, 'SC-12.json'))
  assert.throws(() => loadFixtures(directory), /Missing evaluation fixture\(s\): SC-12/)

  const script = fileURLToPath(new URL('./fixtures.mjs', import.meta.url))
  const result = spawnSync(process.execPath, [script, 'validate', directory], { encoding: 'utf8' })
  assert.equal(result.status, 1)
  assert.match(result.stderr, /SC-12/)
  assert.equal(result.stdout, '')
})

test('keeps the opening, cost and travel edge cases from the backlog', t => {
  const fixtures = Object.fromEntries(loadFixtures(fixtureDirectory(t)).map(fixture => [fixture.scenarioId, fixture]))
  const earlyClose = fixtures['SC-01']
  assert.equal(earlyClose.attractions[0].visitMinutes, 120)
  assert.deepEqual(earlyClose.attractions[1].openingWindowsByDate['2027-06-07'], [['08:00', '10:00']])
  assert.equal(fixtures['SC-05'].trip.budgetVnd - fixtures['SC-06'].trip.budgetVnd, 1)
  const closure = fixtures['SC-12'].attractions[0].openingWindowsByDate
  assert.deepEqual(closure['2027-06-07'], [])
  assert.deepEqual(closure['2027-06-08'], [['08:00', '17:00']])

  const minutes = (id, from, to) => fixtures[id].travelLegs.find(leg => leg.from === from && leg.to === to)?.minutes
  assert.equal(minutes('SC-16', 'A', 'B'), 90)
  assert.equal(minutes('SC-16', 'B', 'A'), 5)
  assert.equal(minutes('SC-17', 'origin', 'A'), undefined)
  assert.equal(minutes('SC-17', 'origin', 'B'), 0)
  assert.equal(minutes('SC-19', 'origin', 'O'), 15)
  assert.equal(minutes('SC-19', 'O', 'A'), 15)
  assert.ok(fixtures['SC-20'].attractions.every(attraction => attraction.openingWindowsByDate['2027-06-07'].length === 0))
})
