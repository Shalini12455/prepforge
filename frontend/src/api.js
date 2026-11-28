export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8080').replace(/\/$/, '')
const TOKEN_KEY = 'prepforge.token'

export const token = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (value) => localStorage.setItem(TOKEN_KEY, value),
  clear: () => localStorage.removeItem(TOKEN_KEY),
}

/** WebSocket address for the same server (http -> ws, https -> wss). */
export const socketUrl = (path) => API_URL.replace(/^http/, 'ws') + path

export class ApiError extends Error {
  constructor(message, status) {
    super(message)
    this.status = status
  }
}

export async function api(path, { method = 'GET', body } = {}) {
  const headers = { Accept: 'application/json', 'X-Timezone': Intl.DateTimeFormat().resolvedOptions().timeZone }
  const isAuthCall = path === '/api/auth/login' || path === '/api/auth/register'
  // The server rejects a stale token even on public routes, so omit it here.
  const sent = isAuthCall ? null : token.get()
  if (sent) headers.Authorization = `Bearer ${sent}`
  const isForm = body instanceof FormData
  if (body && !isForm) headers['Content-Type'] = 'application/json'

  // Free hosting sleeps when idle, so tell the user why a request is slow.
  const slow = setTimeout(() => window.dispatchEvent(new CustomEvent('api-slow', { detail: true })), 4000)
  let response
  try {
    response = await fetch(API_URL + path, {
      method,
      headers,
      body: isForm ? body : body ? JSON.stringify(body) : undefined,
    })
  } catch {
    throw new ApiError('Cannot reach the server. Check your connection and try again in a minute.', 0)
  } finally {
    clearTimeout(slow)
    window.dispatchEvent(new CustomEvent('api-slow', { detail: false }))
  }

  const data = await response.json().catch(() => null)
  if (!response.ok) {
    if (response.status === 401 && sent && sent === token.get()) {
      token.clear()
      window.dispatchEvent(new Event('session-expired'))
    }
    const fallback = response.status === 401 ? 'Please log in again' : `Request failed (${response.status})`
    throw new ApiError(data?.message || fallback, response.status)
  }
  return data
}
