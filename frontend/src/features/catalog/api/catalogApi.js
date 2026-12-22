import { request, requestHeader } from '../../../shared/api/httpClient.js'

export async function getCatalog(signal) {
  const [cities, attractions, interests] = await Promise.all(
    ['cities', 'attractions', 'interests'].map(async (resource) =>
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

export async function getOpeningHours(attractionId, signal) {
  return (await request(`/api/attractions/${encodeURIComponent(attractionId)}/opening-hours`, { signal })).json()
}

export async function getClosures(id, signal) {
  return (await request(`/api/attractions/${encodeURIComponent(id)}/closures`, { signal })).json()
}

export async function setClosure(id, date, closed) {
  return (await request(`/api/attractions/${encodeURIComponent(id)}/closures`, {
    method: 'PUT',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ date, closed }),
  })).json()
}

export async function saveOpeningHours(attractionId, days) {
  return (await request(`/api/attractions/${encodeURIComponent(attractionId)}/opening-hours`, {
    method: 'PUT',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ days }),
  })).json()
}

export async function createStartPoint(cityId, name) {
  return (await request(`/api/cities/${encodeURIComponent(cityId)}/start-points`, {
    method: 'POST',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ name }),
  })).json()
}

export async function getTravelLegs(cityId, signal) {
  return (await request(`/api/cities/${encodeURIComponent(cityId)}/travel-legs`, { signal })).json()
}

export async function saveTravelLegs(cityId, legs) {
  return (await request(`/api/cities/${encodeURIComponent(cityId)}/travel-legs`, {
    method: 'PUT',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ legs }),
  })).json()
}
