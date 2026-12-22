/**
 * HTTP adapter for TravelMate's insertion planner endpoint (POST /api/itineraries/generate).
 * Normalizes the response to the same `{ date, attractionIds }` shape used by baseline.mjs
 * so both methods are evaluated by the identical shared checker.
 */
export function createTravelMatePlanner(baseUrl, fetcher = fetch) {
  const endpoint = new URL('/api/itineraries/generate', baseUrl)

  async function generatePlan(fixture, rankedAttractionIds) {
    const response = await fetcher(endpoint, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ fixture, rankedAttractionIds }),
      signal: AbortSignal.timeout(10000),
    })

    if (!response.ok) {
      throw new Error(`TravelMate itinerary generation failed (HTTP ${response.status})`)
    }

    const generated = await response.json()
    if (!generated || !Array.isArray(generated.days)) {
      throw new Error('TravelMate itinerary generation returned an invalid response')
    }

    const plan = generated.days.map((day) => ({
      date: day.date,
      attractionIds: Array.isArray(day.visits) ? day.visits.map((visit) => visit.attractionId) : [],
    }))

    return { plan, generated }
  }

  return { generatePlan }
}
