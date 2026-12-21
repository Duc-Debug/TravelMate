export class ApiError extends Error {
  constructor(status, details) {
    super(details?.message || 'Không thể kết nối với máy chủ. Vui lòng thử lại.')
    this.status = status
    this.code = details?.code
    this.fields = details?.fields || {}
  }
}

export const requestHeader = { 'X-TravelMate-Request': '1' }

export async function request(path, options) {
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
