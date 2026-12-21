export function createItineraryChecker(baseUrl, fetcher = fetch) {
  const endpoint = new URL('/api/itineraries/check', baseUrl)

  async function checkItinerary(fixture, plan) {
    const response = await fetcher(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ fixture, plan }),
      signal: AbortSignal.timeout(5000),
    })

    if (!response.ok) {
      throw new Error('TravelMate itinerary check failed (HTTP ' + response.status + ')')
    }

    const { violations } = await response.json()
    if (!Array.isArray(violations)) {
      throw new Error('TravelMate itinerary check returned an invalid response')
    }

    return violations
  }

  return {
    checkItinerary,
    async isFeasible(fixture, plan) {
      const violations = await checkItinerary(fixture, plan)
      const hasVisits = plan.some(({ visits, attractionIds }) => (visits ?? attractionIds).length > 0)
      return hasVisits && violations.length === 0
    },
  }
}
