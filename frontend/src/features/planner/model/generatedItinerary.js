import { COST_SCOPE_NOTE, parseTimeToMinutes } from './itinerarySummary.js'

export function summarizeGeneratedDay(day) {
  return day.visits.reduce((summary, visit) => ({
    visitCount: summary.visitCount + 1,
    travelMinutes: summary.travelMinutes + visit.travelMinutes,
    waitingMinutes: summary.waitingMinutes + visit.waitingMinutes,
    visitMinutes: summary.visitMinutes + parseTimeToMinutes(visit.end) - parseTimeToMinutes(visit.start),
    totalCostVnd: summary.totalCostVnd + visit.feeVnd,
  }), { visitCount: 0, travelMinutes: 0, waitingMinutes: 0, visitMinutes: 0, totalCostVnd: 0 })
}

export function summarizeGeneratedItinerary(result) {
  const totals = result.days.map(summarizeGeneratedDay).reduce((summary, day) => ({
    totalVisitCount: summary.totalVisitCount + day.visitCount,
    totalTravelMinutes: summary.totalTravelMinutes + day.travelMinutes,
    totalWaitingMinutes: summary.totalWaitingMinutes + day.waitingMinutes,
    totalVisitMinutes: summary.totalVisitMinutes + day.visitMinutes,
  }), { totalVisitCount: 0, totalTravelMinutes: 0, totalWaitingMinutes: 0, totalVisitMinutes: 0 })
  const remainingBudgetVnd = result.budgetVnd - result.totalFeeVnd
  return {
    ...totals,
    totalCostVnd: result.totalFeeVnd,
    budgetVnd: result.budgetVnd,
    remainingBudgetVnd,
    overBudgetVnd: Math.max(0, -remainingBudgetVnd),
    isOverBudget: remainingBudgetVnd < 0,
    missingTravelLegs: 0,
    hasIncompleteTime: false,
    costScopeNote: COST_SCOPE_NOTE,
  }
}
