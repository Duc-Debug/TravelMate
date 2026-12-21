const TIME_PATTERN = /^(\d{2}):(\d{2})$/

export const COST_SCOPE_NOTE =
  'Chi phí chỉ gồm phí tham quan bằng VND; chưa gồm lưu trú, ăn uống và di chuyển.'

export function parseTimeToMinutes(value) {
  if (typeof value !== 'string') return null
  const match = TIME_PATTERN.exec(value)
  if (!match) return null
  const hours = Number(match[1])
  const minutes = Number(match[2])
  if (hours > 23 || minutes > 59) return null
  return hours * 60 + minutes
}

export function findTravelMinutes(travelLegs, from, to) {
  if (!Array.isArray(travelLegs) || !from || !to) return null
  const leg = travelLegs.find((item) => item.from === from && item.to === to)
  if (!leg || typeof leg.minutes !== 'number' || !Number.isFinite(leg.minutes) || leg.minutes < 0) {
    return null
  }
  return leg.minutes
}

export function summarizeDay(day, fixture) {
  const attractionsById = new Map((fixture?.attractions ?? []).map((item) => [item.id, item]))
  const travelLegs = fixture?.travelLegs ?? []
  const visits = day?.visits ?? []

  let previousPoint = day?.startPointId ?? fixture?.trip?.startPointId ?? null
  let previousEndMinutes = parseTimeToMinutes(day?.start)
  let travelMinutes = 0
  let waitingMinutes = 0
  let visitMinutes = 0
  let totalCostVnd = 0
  let missingTravelLegs = 0
  let hasIncompleteTime = false

  for (const visit of visits) {
    const attraction = attractionsById.get(visit.attractionId)
    if (attraction) {
      visitMinutes += attraction.visitMinutes
      totalCostVnd += attraction.feeVnd
    }

    const legMinutes = previousPoint
      ? findTravelMinutes(travelLegs, previousPoint, visit.attractionId)
      : null

    if (legMinutes === null) {
      missingTravelLegs += 1
    } else {
      travelMinutes += legMinutes
    }

    const visitStartMinutes = parseTimeToMinutes(visit.start)
    if (visitStartMinutes === null) {
      hasIncompleteTime = true
      previousEndMinutes = null
    } else {
      if (legMinutes !== null && previousEndMinutes !== null) {
        const arrivalMinutes = previousEndMinutes + legMinutes
        waitingMinutes += Math.max(0, visitStartMinutes - arrivalMinutes)
      }
      previousEndMinutes = attraction ? visitStartMinutes + attraction.visitMinutes : visitStartMinutes
    }

    previousPoint = visit.attractionId
  }

  return {
    date: day.date,
    visitCount: visits.length,
    travelMinutes,
    waitingMinutes,
    visitMinutes,
    totalCostVnd,
    missingTravelLegs,
    hasIncompleteTime,
  }
}

export function summarizeItinerary(fixture, days) {
  const daySummaries = (days ?? []).map((day) => summarizeDay(day, fixture))

  let totalVisitCount = 0
  let totalTravelMinutes = 0
  let totalWaitingMinutes = 0
  let totalVisitMinutes = 0
  let totalCostVnd = 0
  let missingTravelLegs = 0
  let hasIncompleteTime = false

  for (const day of daySummaries) {
    totalVisitCount += day.visitCount
    totalTravelMinutes += day.travelMinutes
    totalWaitingMinutes += day.waitingMinutes
    totalVisitMinutes += day.visitMinutes
    totalCostVnd += day.totalCostVnd
    missingTravelLegs += day.missingTravelLegs
    hasIncompleteTime = hasIncompleteTime || day.hasIncompleteTime
  }

  const rawBudget = fixture?.trip?.budgetVnd
  const budgetVnd = typeof rawBudget === 'number' && Number.isFinite(rawBudget) ? rawBudget : 0
  const remainingBudgetVnd = budgetVnd - totalCostVnd
  const overBudgetVnd = Math.max(0, totalCostVnd - budgetVnd)

  return {
    days: daySummaries,
    trip: {
      totalVisitCount,
      totalTravelMinutes,
      totalWaitingMinutes,
      totalVisitMinutes,
      totalCostVnd,
      budgetVnd,
      remainingBudgetVnd,
      overBudgetVnd,
      isOverBudget: totalCostVnd > budgetVnd,
      missingTravelLegs,
      hasIncompleteTime,
      costScopeNote: COST_SCOPE_NOTE,
    },
  }
}
