import test from 'node:test'
import assert from 'node:assert/strict'
import { summarize } from './performance.mjs'

test('TECH-04 counts inclusive boundary and rejects incomplete or failed runs', () => {
  const runs = Array.from({ length: 20 }, () => ({ ms: 3000, valid: true }))
  assert.equal(summarize(runs).passed, true)
  assert.equal(summarize(runs.slice(1)).passed, false)
  runs[0].ms = 3000.001
  assert.deepEqual(summarize(runs), { withinLimit: 19, passed: true })
  runs[1].ms = 3001
  assert.deepEqual(summarize(runs), { withinLimit: 18, passed: false })
  runs[1] = { ms: 2, valid: false }
  assert.equal(summarize(runs).passed, false)
})
