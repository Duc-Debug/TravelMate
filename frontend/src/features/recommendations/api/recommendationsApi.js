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
