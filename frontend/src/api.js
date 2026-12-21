class ApiError extends Error {
  constructor(status, details) {
    super(details?.message || 'Không thể kết nối với máy chủ. Vui lòng thử lại.')
    this.status = status
    this.fields = details?.fields || {}
  }
}

async function request(path, options) {
  let response
  try {
    response = await fetch(path, options)
  } catch (error) {
    if (error.name === 'AbortError') throw error
    throw new ApiError(0)
  }
  if (!response.ok) {
    const details = await response.json().catch(() => null)
    throw new ApiError(response.status, details)
  }
  return response
}

const sessionPath = '/api/session'
const requestHeader = { 'X-TravelMate-Request': '1' }

export async function signIn(email, password) {
  return (await request(sessionPath, {
    method: 'POST',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })).json()
}

export async function signOut() {
  await request(sessionPath, { method: 'DELETE', headers: requestHeader })
}

export async function getTrips(signal) {
  return (await request('/api/trips', { signal })).json()
}

export async function getAttractions(signal) {
  return (await request('/api/attractions', { signal })).json()
}
