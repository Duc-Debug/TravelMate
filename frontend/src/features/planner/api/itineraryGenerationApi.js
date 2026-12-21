import { request } from '../../../shared/api/httpClient.js'

export async function generateSavedItinerary(id, signal) {
  const response = await request(`/api/trip-requirements/${encodeURIComponent(id)}/itinerary/generate`, {
    method: 'POST', signal,
  })
  const result = await response.json()
  if (!Array.isArray(result.days) || !Array.isArray(result.violations) || typeof result.canConfirm !== 'boolean') {
    throw new Error('Invalid itinerary generation response')
  }
  return result
}
