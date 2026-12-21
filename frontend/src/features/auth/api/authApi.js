import { request, requestHeader } from '../../../shared/api/httpClient.js'

const sessionPath = '/api/session'

async function sessionData(response) {
  const session = await response.json()
  const serverTime = Date.parse(response.headers.get('Date'))
  return {
    ...session,
    remainingMs: Date.parse(session.expiresAt) - (Number.isNaN(serverTime) ? Date.now() : serverTime),
  }
}

export async function getSession(signal) {
  try {
    return await sessionData(await request(sessionPath, { signal }))
  } catch (error) {
    if (error.status === 401) return null
    throw error
  }
}

export async function signIn(email, password) {
  return sessionData(await request(sessionPath, {
    method: 'POST',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  }))
}

export async function registerTraveler(email, password) {
  await request('/api/accounts', {
    method: 'POST',
    headers: { ...requestHeader, 'Content-Type': 'application/json' },
    body: JSON.stringify({ email, password }),
  })
}

export async function signOut() {
  await request(sessionPath, { method: 'DELETE', headers: requestHeader })
}
