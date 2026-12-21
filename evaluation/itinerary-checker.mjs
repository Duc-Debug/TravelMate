function toMinutes(time) {
  const [hours, minutes] = time.split(':').map(Number)
  return hours * 60 + minutes
}

function earliestOpenStart(windows, arrival, visitMinutes) {
  const starts = windows.map(([open, close]) => {
    const start = Math.max(arrival, open)
    return start + visitMinutes <= close ? start : Infinity
  })
  const start = Math.min(...starts)
  return Number.isFinite(start) ? start : arrival
}

function legKey(from, to) {
  return from + '>' + to
}

export function checkItinerary(fixture, plan) {
  const days = new Map(fixture.trip.days.map(day => [day.date, day]))
  const attractions = new Map(fixture.attractions.map(attraction => [attraction.id, attraction]))
  const travelMinutes = new Map(fixture.travelLegs.map(leg => [legKey(leg.from, leg.to), leg.minutes]))
  const visited = new Set()
  const violations = []
  let totalFeeVnd = 0

  for (const proposedDay of plan) {
    const { date } = proposedDay
    const day = days.get(date)
    if (!day) throw new Error('Itinerary date is outside the fixture: ' + date)

    const dayStart = toMinutes(day.start)
    const dayEnd = toMinutes(day.end)
    const visits = proposedDay.visits ?? proposedDay.attractionIds.map(attractionId => ({ attractionId }))
    const scheduledVisits = []
    let from = fixture.trip.startPointId
    let previousEnd = dayStart
    let outsideDay = false

    for (const [index, visit] of visits.entries()) {
      const { attractionId } = visit
      const attraction = attractions.get(attractionId)
      const location = { date, attractionId, visit: index + 1 }
      if (!attraction) throw new Error('Unknown attraction in itinerary: ' + attractionId)

      if (!attraction.active) violations.push({ code: 'INACTIVE_ATTRACTION', ...location })
      if (visited.has(attractionId)) violations.push({ code: 'DUPLICATE_VISIT', ...location })
      visited.add(attractionId)
      totalFeeVnd += attraction.feeVnd

      const legMinutes = from === attractionId ? 0 : travelMinutes.get(legKey(from, attractionId))
      const leg = { ...location, from, to: attractionId }
      if (legMinutes === undefined) violations.push({ code: 'MISSING_TRAVEL_LEG', ...leg })

      const arrival = previousEnd === null || legMinutes === undefined ? null : previousEnd + legMinutes
      const windows = (attraction.openingWindowsByDate[date] ?? []).map(window => window.map(toMinutes))
      let start = visit.start === undefined ? null : toMinutes(visit.start)
      if (start === null && arrival !== null) {
        start = earliestOpenStart(windows, arrival, attraction.visitMinutes)
      }

      if (start !== null) {
        const end = start + attraction.visitMinutes
        if (scheduledVisits.some(earlier => start < earlier.end && end > earlier.start)) {
          violations.push({ code: 'OVERLAPPING_VISITS', ...location })
        }
        if (arrival !== null && start < arrival && (index > 0 || legMinutes > 0)) {
          violations.push({ code: 'INSUFFICIENT_TRAVEL_TIME', ...leg, minutesShort: arrival - start })
        }
        if (!windows.some(([opens, closes]) => start >= opens && end <= closes)) {
          violations.push({ code: 'OPENING_HOURS', ...location })
        }
        outsideDay ||= start < dayStart || end > dayEnd
        scheduledVisits.push({ start, end })
        previousEnd = end
      } else {
        previousEnd = null
      }

      from = attractionId
    }

    if (outsideDay) violations.push({ code: 'DAY_LIMIT', date })
  }

  if (totalFeeVnd > fixture.trip.budgetVnd) {
    violations.push({ code: 'BUDGET', amountOverVnd: totalFeeVnd - fixture.trip.budgetVnd })
  }

  return violations
}

export function isFeasible(fixture, plan) {
  return checkItinerary(fixture, plan).length === 0
}
