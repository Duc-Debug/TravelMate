import { request, requestHeader } from '../../../shared/api/httpClient.js'

export async function getTrips(signal) {
  return (await request('/api/trips', { signal })).json()
}

export async function renameTrip(id, title) {
  await request(`/api/trips/${encodeURIComponent(id)}`, {
    method: 'PATCH',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ title }),
  })
}
