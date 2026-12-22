import { request, requestHeader } from '../../../shared/api/httpClient.js'

export async function prefillTripRequirements(description, signal) {
  const response = await request('/api/trip-requirements/prefill', {
    method: 'POST',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ description }),
    signal,
  })
  const proposal = await response.json()
  if (!proposal || !Array.isArray(proposal.days) || !Array.isArray(proposal.interests)
    || !proposal.issues || typeof proposal.issues !== 'object' || Array.isArray(proposal.issues)) {
    throw new Error('Dữ liệu AI không hợp lệ. Bạn có thể tiếp tục nhập tay.')
  }
  return proposal
}
