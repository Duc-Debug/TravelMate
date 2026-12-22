import { request, requestHeader } from '../../../shared/api/httpClient.js'

const path = '/api/trip-requirements'

export async function getTripOptions(signal) {
  return (await request(path + '/options', { signal })).json()
}

export async function createTripRequirements(values) {
  return (await request(path, {
    method: 'POST',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify(values),
  })).json()
}

export async function listTripRequirements(signal) {
  return (await request(path, { signal })).json()
}

export async function getTripRequirements(id, signal) {
  return (await request(path + '/' + encodeURIComponent(id), { signal })).json()
}

export async function updateTripRequirements(id, revision, requirements, allowVisitRemoval = false) {
  return (await request(path + '/' + encodeURIComponent(id), {
    method: 'PUT',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ revision, requirements, allowVisitRemoval }),
  })).json()
}
