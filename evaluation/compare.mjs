/**
 * Paired comparison engine for US-11 (BR-21, BR-22, BR-23).
 * Evaluates Baseline (BL) and TravelMate (TM) using identical inputs and checker outputs.
 */

export function getSelectedInterests(fixture) {
  const entries = Object.entries(fixture?.trip?.interests ?? {})
    .filter(([, weight]) => Number.isFinite(weight) && weight > 0)
    .map(([interest]) => interest)

  if (entries.length === 0) {
    throw new Error(`Fixture ${fixture?.scenarioId ?? '(unknown)'} has no selected interests (BR-23)`)
  }
  return new Set(entries)
}

function getAttractionCategories(attraction) {
  if (Array.isArray(attraction?.interests)) {
    return attraction.interests
  }
  return attraction?.interest ? [attraction.interest] : []
}

function extractDayAttractionIds(day) {
  if (Array.isArray(day?.attractionIds)) {
    return day.attractionIds
  }
  if (Array.isArray(day?.visits)) {
    return day.visits.map((visit) => visit.attractionId)
  }
  return []
}

/**
 * Computes preference coverage per BR-23:
 * unique selected interests visited / total selected interests.
 * Empty itineraries always return 0.
 */
export function computePreferenceCoverage(fixture, plan) {
  const selected = getSelectedInterests(fixture)
  const visitedIds = (plan ?? []).flatMap(extractDayAttractionIds)
  if (visitedIds.length === 0) {
    return 0
  }

  const attractionsById = new Map((fixture.attractions ?? []).map((item) => [item.id, item]))
  const matched = new Set()

  for (const id of visitedIds) {
    const attraction = attractionsById.get(id)
    for (const category of getAttractionCategories(attraction)) {
      if (selected.has(category)) {
        matched.add(category)
      }
    }
  }

  return matched.size / selected.size
}

/**
 * Computes total directional travel minutes for a plan using fixture.travelLegs.
 */
export function computeTravelMinutes(fixture, plan) {
  const legMap = new Map(
    (fixture.travelLegs ?? []).map((leg) => [`${leg.from}>${leg.to}`, leg.minutes]),
  )
  const dayStartPoints = new Map(
    (fixture.trip?.days ?? []).map((day) => [day.date, day.startPointId ?? fixture.trip.startPointId]),
  )

  let totalMinutes = 0
  for (const day of plan ?? []) {
    const ids = extractDayAttractionIds(day)
    if (ids.length === 0) continue

    let from = dayStartPoints.get(day.date) ?? fixture.trip?.startPointId
    for (const to of ids) {
      const minutes = legMap.get(`${from}>${to}`)
      if (Number.isFinite(minutes)) {
        totalMinutes += minutes
      }
      from = to
    }
  }
  return totalMinutes
}

/**
 * Deduplicates violations per (code, target object) per BR-22.
 */
export function deduplicateViolations(violations) {
  const seen = new Set()
  const unique = []
  const byType = {}

  for (const violation of violations ?? []) {
    const key = [
      violation.code ?? '',
      violation.date ?? '',
      violation.visit ?? '',
      violation.attractionId ?? '',
      violation.from ?? '',
      violation.to ?? '',
    ].join('|')

    if (seen.has(key)) continue
    seen.add(key)
    unique.push(violation)
    byType[violation.code] = (byType[violation.code] ?? 0) + 1
  }

  return { unique, byType }
}

/**
 * Evaluates a single planner's output on one scenario fixture.
 */
export function evaluateMethodResult(fixture, plan, violations) {
  const visitCount = (plan ?? []).reduce((sum, day) => sum + extractDayAttractionIds(day).length, 0)
  const empty = visitCount === 0
  const { unique, byType } = deduplicateViolations(violations)
  const violationCount = unique.length
  const feasible = !empty && violationCount === 0
  const preferenceCoverage = computePreferenceCoverage(fixture, plan)
  const travelMinutes = computeTravelMinutes(fixture, plan)

  return {
    scenarioId: fixture.scenarioId,
    fixtureVersion: fixture.fixtureVersion,
    empty,
    feasible,
    visitCount,
    travelMinutes,
    preferenceCoverage,
    violationCount,
    violationsByType: byType,
    violations: unique,
    plan,
  }
}

function aggregateMethodResults(results) {
  const violationsByType = {}
  let totalViolations = 0
  let coverageSum = 0
  let totalVisits = 0
  let totalTravelMinutes = 0
  let feasibleCount = 0
  let emptyCount = 0

  for (const item of results) {
    totalViolations += item.violationCount
    coverageSum += item.preferenceCoverage
    totalVisits += item.visitCount
    totalTravelMinutes += item.travelMinutes
    if (item.feasible) feasibleCount += 1
    if (item.empty) emptyCount += 1

    for (const [code, count] of Object.entries(item.violationsByType)) {
      violationsByType[code] = (violationsByType[code] ?? 0) + count
    }
  }

  return {
    count: results.length,
    totalViolations,
    violationsByType,
    averageCoverage: results.length > 0 ? coverageSum / results.length : 0,
    totalVisits,
    totalTravelMinutes,
    feasibleCount,
    emptyCount,
  }
}

/**
 * Compares Baseline (BL) and TravelMate (TM) results across all scenario fixtures.
 * Marks the comparison incomplete and reports missing scenario IDs if any pair is missing (BR-21).
 */
export function compareScenarioPairs(fixtures, baselineResultsById, travelMateResultsById) {
  const missingScenarios = []
  const invalidPairs = []
  const scenarios = []
  const blCompleteList = []
  const tmCompleteList = []

  for (const fixture of fixtures) {
    const id = fixture.scenarioId
    const bl = baselineResultsById?.[id] ?? null
    const tm = travelMateResultsById?.[id] ?? null

    const missingMethods = []
    if (!bl) missingMethods.push('BL')
    if (!tm) missingMethods.push('TM')

    if (missingMethods.length > 0) {
      missingScenarios.push({ scenarioId: id, missingMethods })
    } else if (bl.scenarioId !== id || tm.scenarioId !== id) {
      invalidPairs.push({ scenarioId: id, reason: 'SCENARIO_ID_MISMATCH' })
    } else if (!Number.isInteger(fixture.fixtureVersion)
      || bl.fixtureVersion !== fixture.fixtureVersion || tm.fixtureVersion !== fixture.fixtureVersion) {
      invalidPairs.push({
        scenarioId: id,
        reason: 'FIXTURE_VERSION_MISMATCH',
        expectedVersion: fixture.fixtureVersion,
        baselineVersion: bl.fixtureVersion ?? null,
        travelMateVersion: tm.fixtureVersion ?? null,
      })
    } else {
      blCompleteList.push(bl)
      tmCompleteList.push(tm)
    }

    scenarios.push({ scenarioId: id, bl, tm })
  }

  return {
    complete: blCompleteList.length === fixtures.length,
    expectedPairs: fixtures.length,
    completedPairs: blCompleteList.length,
    missingScenarios,
    invalidPairs,
    scenarios,
    aggregates: {
      bl: aggregateMethodResults(blCompleteList),
      tm: aggregateMethodResults(tmCompleteList),
    },
  }
}

function formatPercent(ratio) {
  return `${Math.round(ratio * 1000) / 10}%`
}

/**
 * Formats a Markdown comparison report matching the US-11 evaluation table.
 */
export function formatComparisonMarkdown(report, sampleIds = ['SC-01', 'SC-11', 'SC-16', 'SC-20']) {
  const lines = [
    '# So sánh TravelMate (TM) và Baseline (BL)',
    '',
    `- **Trạng thái đối chiếu:** ${report.complete ? 'ĐỦ CẶP (COMPLETE)' : 'CHƯA ĐỦ CẶP (INCOMPLETE)'} (${report.completedPairs}/${report.expectedPairs} cặp)`,
  ]

  if (report.missingScenarios.length) {
    const missingText = report.missingScenarios
      .map((item) => `${item.scenarioId} (thiếu ${item.missingMethods.join(', ')})`)
      .join('; ')
    lines.push(`- **Kịch bản thiếu kết quả:** ${missingText}`)
  }

  const invalidIds = new Set()
  for (const pair of report.invalidPairs ?? []) {
    invalidIds.add(pair.scenarioId)
    const detail = pair.reason === 'SCENARIO_ID_MISMATCH'
      ? 'sai mã ca'
      : `phiên bản yêu cầu ${pair.expectedVersion}, BL ${pair.baselineVersion ?? 'thiếu'}, TM ${pair.travelMateVersion ?? 'thiếu'}`
    lines.push(`- ${pair.scenarioId} không hợp lệ (${detail}), đã loại khỏi tổng hợp.`)
  }
  const { bl, tm } = report.aggregates
  lines.push(
    '',
    '## Tổng hợp chỉ số',
    '',
    '| Chỉ số | Baseline (BL) | TravelMate (TM) |',
    '| --- | ---: | ---: |',
    `| Số ca có kết quả | ${bl.count} | ${tm.count} |`,
    `| Tổng vi phạm | ${bl.totalViolations} | ${tm.totalViolations} |`,
    `| Bao phủ sở thích trung bình | ${formatPercent(bl.averageCoverage)} | ${formatPercent(tm.averageCoverage)} |`,
    `| Tổng lượt tham quan | ${bl.totalVisits} | ${tm.totalVisits} |`,
    `| Tổng phút di chuyển | ${bl.totalTravelMinutes} | ${tm.totalTravelMinutes} |`,
    `| Số ca khả thi | ${bl.feasibleCount} | ${tm.feasibleCount} |`,
    `| Số lịch trống | ${bl.emptyCount} | ${tm.emptyCount} |`,
    '',
    '## Chi tiết 20 kịch bản',
    '',
    '| Mã ca | Lỗi BL | Lỗi TM | Phủ BL | Phủ TM | Lượt BL | Lượt TM | Phút đi BL | Phút đi TM | Trạng thái |',
    '| --- | ---: | ---: | ---: | ---: | ---: | ---: | ---: | ---: | --- |',
  )

  for (const { scenarioId, bl: blRow, tm: tmRow } of report.scenarios) {
    const errBl = blRow ? blRow.violationCount : 'THIẾU'
    const errTm = tmRow ? tmRow.violationCount : 'THIẾU'
    const covBl = blRow ? formatPercent(blRow.preferenceCoverage) : 'THIẾU'
    const covTm = tmRow ? formatPercent(tmRow.preferenceCoverage) : 'THIẾU'
    const visBl = blRow ? `${blRow.visitCount}${blRow.empty ? ' (trống)' : ''}` : 'THIẾU'
    const visTm = tmRow ? `${tmRow.visitCount}${tmRow.empty ? ' (trống)' : ''}` : 'THIẾU'
    const minBl = blRow ? blRow.travelMinutes : 'THIẾU'
    const minTm = tmRow ? tmRow.travelMinutes : 'THIẾU'
    const status = invalidIds.has(scenarioId) ? 'Cặp không hợp lệ' : !blRow || !tmRow
      ? 'Thiếu cặp'
      : tmRow.empty && blRow.empty
        ? 'Cả hai trống'
        : tmRow.feasible && blRow.feasible
          ? 'Đủ cặp khả thi'
          : 'Có ca không khả thi'

    lines.push(`| ${scenarioId} | ${errBl} | ${errTm} | ${covBl} | ${covTm} | ${visBl} | ${visTm} | ${minBl} | ${minTm} | ${status} |`)
  }

  lines.push('', '## Lịch mẫu đối chiếu', '')
  for (const id of sampleIds) {
    const pair = report.scenarios.find((item) => item.scenarioId === id)
    if (!pair || invalidIds.has(id)) continue
    lines.push(`### ${id}`)
    lines.push(`- **BL:** ${formatPlanInline(pair.bl)}`)
    lines.push(`- **TM:** ${formatPlanInline(pair.tm)}`)
    lines.push('')
  }

  return lines.join('\n')
}

function formatPlanInline(result) {
  if (!result) return 'THIẾU KẾT QUẢ'
  if (result.empty) return 'Lịch trống (0 lượt, 0% bao phủ, không khả thi)'
  const daysText = result.plan
    .map((day) => `${day.date}: [${extractDayAttractionIds(day).join(' -> ')}]`)
    .join(' | ')
  return `${daysText} (${result.visitCount} lượt, ${result.travelMinutes} phút đi, phủ ${formatPercent(result.preferenceCoverage)}, ${result.violationCount} lỗi)`
}
