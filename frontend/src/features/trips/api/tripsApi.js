import { request } from '../../../shared/api/httpClient.js'

export async function getTrips(signal) {
  return (await request('/api/trips', { signal })).json()
}
