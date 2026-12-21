import { request } from '../../../shared/api/httpClient.js'

export async function getAttractions(signal) {
  return (await request('/api/attractions', { signal })).json()
}
