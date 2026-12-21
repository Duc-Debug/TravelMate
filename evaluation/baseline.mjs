export async function buildBaseline(fixture, rankedAttractionIds, isFeasible) {
  let plan = fixture.trip.days.map(({ date }) => ({ date, attractionIds: [] }))

  for (const attractionId of rankedAttractionIds) {
    for (const [index, day] of plan.entries()) {
      const proposed = plan.slice()
      proposed[index] = { ...day, attractionIds: [...day.attractionIds, attractionId] }
      if (await isFeasible(fixture, proposed)) {
        plan = proposed
        break
      }
    }
  }

  return plan
}
