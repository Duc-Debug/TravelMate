import { request } from '../../../shared/api/httpClient.js'

export async function checkItinerary(fixture, days, signal) {
  const plan = days.map(({ date, visits }) => ({
    date,
    visits: visits.map(({ attractionId, start }) => ({ attractionId, start })),
  }))
  const response = await request('/api/itineraries/check', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ fixture, plan }),
    signal,
  })
  const { violations } = await response.json()
  if (!Array.isArray(violations)) throw new Error('Invalid itinerary check response')
  return violations
}
