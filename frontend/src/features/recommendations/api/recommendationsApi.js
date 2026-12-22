import { request } from '../../../shared/api/httpClient.js'

export async function rankAttractions(payload, { signal } = {}) {
  const response = await request('/api/recommendations', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(payload),
    signal,
  })
  return response.json()
}

export function rankTrip(trip, labels, signal) {
  return rankAttractions({
    city: trip.cityName,
    budgetVnd: Math.min(trip.budgetVnd, 2147483647),
    preferences: Object.entries(trip.interests).map(([id, weight]) => ({ interest: labels.get(id) ?? id, weight })),
  }, { signal })
}
