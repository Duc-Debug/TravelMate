import { request, requestHeader } from '../../../shared/api/httpClient.js'

export async function openItinerary(tripId, signal) {
  return (await request(`/api/trips/${tripId}/itinerary`, { signal })).json()
}

export async function checkItinerary(tripId, revision, days, signal) {
  const { violations } = await submitItinerary(tripId, '/check', 'POST', revision, days, signal)
  return violations
}

export function saveItinerary(tripId, revision, days) {
  return submitItinerary(tripId, '', 'PUT', revision, days)
}

export async function previewItinerary(tripId, revision, signal) {
  const response = await request(`/api/trips/${tripId}/itinerary/preview`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ revision }),
    signal,
  })
  const result = await response.json()
  if (!Array.isArray(result?.days) || typeof result.canConfirm !== 'boolean') {
    throw new Error('Máy chủ trả về bản xem trước không hợp lệ.')
  }
  return result
}

export function replaceItinerary(tripId, revision, days) {
  return submitItinerary(tripId, '/replace', 'PUT', revision, days)
}

export async function confirmItinerary(tripId, revision) {
  const response = await request(`/api/trips/${tripId}/itinerary/confirm`, {
    method: 'POST',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ revision }),
  })
  const result = await response.json()
  if (!Array.isArray(result.violations) || !Number.isSafeInteger(result.revision)) {
    throw new Error('Invalid itinerary response')
  }
  return result
}

async function submitItinerary(tripId, suffix, method, revision, days, signal) {
  const plan = days.map(({ date, visits }) => ({
    date,
    visits: visits.map(({ attractionId, start }) => ({ attractionId, start })),
  }))
  const response = await request(`/api/trips/${tripId}/itinerary${suffix}`, {
    method,
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ revision, plan }),
    signal,
  })
  const result = await response.json()
  if (!Array.isArray(result.violations) || !Number.isSafeInteger(result.revision)) {
    throw new Error('Invalid itinerary response')
  }
  return result
}

export async function generateItinerary(fixture, rankedAttractionIds, signal) {
  const response = await request('/api/itineraries/generate', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ fixture, rankedAttractionIds }),
    signal,
  })
  const data = await response.json()
  if (!Array.isArray(data?.days)) throw new Error('Invalid itinerary generate response')
  return data
}
