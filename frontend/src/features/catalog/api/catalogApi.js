import { request, requestHeader } from '../../../shared/api/httpClient.js'

export async function getAttractions(signal) {
  return (await request('/api/attractions', { signal })).json()
}

export async function renameAttraction(id, name) {
  await request(`/api/attractions/${encodeURIComponent(id)}`, {
    method: 'PATCH',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ name }),
  })
}
