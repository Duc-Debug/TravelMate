import { request, requestHeader } from '../../../shared/api/httpClient.js'

export async function getCatalog(signal) {
  const [cities, attractions, interests] = await Promise.all(
    ['cities', 'attractions', 'interests'].map(async resource =>
      (await request('/api/' + resource, { signal })).json()
    )
  )
  return { cities, attractions, interests }
}

export async function writeCatalog(resource, id, data) {
  const path = '/api/' + resource + (id ? '/' + encodeURIComponent(id) : '')
  const response = await request(path, {
    method: data.active === false ? 'PATCH' : id ? 'PUT' : 'POST',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify(data),
  })
  return response.status === 204 ? null : response.json()
}
