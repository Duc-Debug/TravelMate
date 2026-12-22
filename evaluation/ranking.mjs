/**
 * Ranks active attractions for an evaluation fixture using US-05 / BR-11 rules:
 * total matched interest weight DESC, feeVnd ASC, then attraction id ASC.
 */
export function rankAttractions(fixture) {
  const interests = fixture?.trip?.interests
  if (!interests || typeof interests !== 'object' || Object.keys(interests).length === 0) {
    throw new Error(`Fixture ${fixture?.scenarioId ?? '(unknown)'} is missing trip interests`)
  }

  const budgetVnd = fixture.trip.budgetVnd
  const eligible = (fixture.attractions ?? [])
    .filter((attraction) => attraction.active !== false && attraction.feeVnd <= budgetVnd)
    .map((attraction) => ({
      id: attraction.id,
      feeVnd: attraction.feeVnd,
      score: scoreAttraction(attraction, interests),
    }))

  eligible.sort((left, right) => {
    if (left.score !== right.score) {
      return right.score - left.score
    }
    if (left.feeVnd !== right.feeVnd) {
      return left.feeVnd - right.feeVnd
    }
    return left.id < right.id ? -1 : left.id > right.id ? 1 : 0
  })

  return eligible.map((item) => item.id)
}

function scoreAttraction(attraction, weightsByInterest) {
  const categories = Array.isArray(attraction.interests)
    ? attraction.interests
    : attraction.interest
      ? [attraction.interest]
      : []

  const seen = new Set()
  let score = 0
  for (const category of categories) {
    if (seen.has(category)) continue
    seen.add(category)
    const weight = weightsByInterest[category]
    if (Number.isFinite(weight) && weight > 0) {
      score += weight
    }
  }
  return score
}
