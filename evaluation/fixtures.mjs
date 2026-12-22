import { existsSync, mkdirSync, readFileSync, writeFileSync } from 'node:fs'
import { join, resolve } from 'node:path'
import { fileURLToPath } from 'node:url'

const fixtureVersion = 1
const attractionIds = 'ABCDEFGHIJKLMNOPQRSTUVWXY'
const interestNames = { V: 'culture', B: 'beach', T: 'nature', M: 'food' }
const standardInterests = ['culture', 'beach', 'culture', 'nature', 'food']
const standardFees = [50000, 40000, 60000, 30000, 20000]
const standardWindows = [['08:00', '17:00']]
const startPointId = 'origin'

const onlyFirstTwoActive = { activeIds: 'AB' }
const cases = {
  'SC-01': [2, 1, 100000, 'V5 B4', {
    durations: { A: 120 },
    windowsById: { A: [['09:00', '17:00']], B: [['08:00', '10:00']] },
  }],
  'SC-02': [5, 1, 200000, 'V4 B3'],
  'SC-03': [8, 1, 250000, 'V4 B3 T2', { dayEnd: '11:00' }],
  'SC-04': [10, 1, 0, 'V5 B2', { fees: { A: 0, B: 0 } }],
  'SC-05': [12, 1, 90000, 'V5 B4', onlyFirstTwoActive],
  'SC-06': [15, 1, 89999, 'V5 B4', onlyFirstTwoActive],
  'SC-07': [10, 1, 300000, 'V5 T3', { windowsByInterest: { culture: [['13:00', '17:00']] } }],
  'SC-08': [12, 1, 300000, 'B5 V2', { dayEnd: '09:15' }],
  'SC-09': [15, 2, 450000, 'V4 B4 T2', { dayOverrides: [{ end: '10:00' }, { start: '13:00' }] }],
  'SC-10': [12, 1, 300000, 'V5 B3', { windows: [['08:00', '11:00'], ['13:00', '17:00']] }],
  'SC-11': [18, 1, 450000, 'V5 B4 T3', {
    windowsByInterest: { culture: [['12:00', '17:00']], beach: [['08:00', '10:00']] },
  }],
  'SC-12': [15, 2, 400000, 'V4 T5', { closedOnMonday: 'AC' }],
  'SC-13': [15, 1, 100000, 'V5 B1 T2'],
  'SC-14': [15, 1, 100000, 'V1 B5 T2'],
  'SC-15': [20, 1, 250000, 'V3 B3 T3 M3', { fee: 50000 }],
  'SC-16': [15, 1, 300000, 'V5 B4', { legs: { 'A>B': 90, 'B>A': 5 } }],
  'SC-17': [16, 1, 350000, 'V4 B4 T4', { legs: { 'origin>A': null, 'origin>B': 0 } }],
  'SC-18': [20, 3, 300000, 'V5 T4 B3 M2'],
  'SC-19': [25, 7, 1500000, 'V3 B3 T3 M3', { dayEnd: '12:00' }],
  'SC-20': [10, 1, 300000, 'V4 B2', { windows: [] }],
}

export function buildFixture(scenarioId, [attractionCount, dayCount, budgetVnd, interestWeights, options = {}]) {
  const ids = Array.from({ length: attractionCount }, (_, index) => attractionIds[index] ?? 'P' + (index + 1))
  const days = Array.from({ length: dayCount }, (_, index) => ({
    date: new Date(Date.UTC(2027, 5, 7 + index)).toISOString().slice(0, 10),
    start: '08:00',
    end: options.dayEnd ?? '17:00',
    ...options.dayOverrides?.[index],
  }))

  const interests = Object.fromEntries(interestWeights.split(' ').map(([code, weight]) => [
    interestNames[code], Number(weight),
  ]))

  const attractions = ids.map((id, index) => {
    const interest = standardInterests[index % standardInterests.length]
    const windows = options.windowsById?.[id] ?? options.windowsByInterest?.[interest]
      ?? options.windows ?? standardWindows

    return {
      id,
      interest,
      active: options.activeIds?.includes(id) ?? true,
      feeVnd: options.fees?.[id] ?? options.fee ?? standardFees[index % standardFees.length],
      visitMinutes: options.durations?.[id] ?? 60,
      openingWindowsByDate: Object.fromEntries(days.map(({ date }) => [
        date, date === '2027-06-07' && options.closedOnMonday?.includes(id) ? [] : windows,
      ])),
    }
  })

  const travelLegs = [startPointId, ...ids].flatMap(from => ids.flatMap(to => {
    const override = options.legs?.[from + '>' + to]
    return from === to || override === null ? [] : [{ from, to, minutes: override ?? 15 }]
  }))

  return { fixtureVersion, scenarioId, trip: { startPointId, budgetVnd, interests, days }, attractions, travelLegs }
}

export function generateFixtures(directory) {
  mkdirSync(directory, { recursive: true })
  for (const [id, scenario] of Object.entries(cases)) {
    const fixture = buildFixture(id, scenario)
    writeFileSync(join(directory, id + '.json'), JSON.stringify(fixture, null, 2) + '\n', 'utf8')
  }
}

export function loadFixtures(directory) {
  const ids = Object.keys(cases)
  const missing = ids.filter(id => !existsSync(join(directory, id + '.json')))
  if (missing.length > 0) {
    throw new Error('Missing evaluation fixture(s): ' + missing.join(', '))
  }

  return ids.map(id => {
    const fixture = JSON.parse(readFileSync(join(directory, id + '.json'), 'utf8'))
    if (fixture.scenarioId !== id || fixture.fixtureVersion !== fixtureVersion) {
      throw new Error('Unexpected ID or version in evaluation fixture ' + id)
    }
    return fixture
  })
}

function run([command, directory]) {
  if (!directory || !['generate', 'validate'].includes(command)) {
    throw new Error('Usage: node evaluation/fixtures.mjs <generate|validate> <directory>')
  }
  if (command === 'generate') {
    generateFixtures(directory)
  }
  const fixtures = loadFixtures(directory)
  console.log(fixtures.length + ' evaluation fixtures, version ' + fixtureVersion)
}

if (process.argv[1] && resolve(process.argv[1]) === fileURLToPath(import.meta.url)) {
  try {
    run(process.argv.slice(2))
  } catch (error) {
    console.error(error.message)
    process.exitCode = 1
  }
}
