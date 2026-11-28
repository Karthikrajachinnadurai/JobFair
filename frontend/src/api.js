// Talks to the Spring Boot backend. Every request carries the login token.
export const API_URL = (import.meta.env.VITE_API_URL || 'http://localhost:8081').replace(/\/$/, '')

const STORAGE_KEY = 'mjf_auth'

export function loadAuth() {
  try {
    const auth = JSON.parse(localStorage.getItem(STORAGE_KEY))
    if (!auth || !auth.token) return null
    if (auth.expiresAt && new Date(auth.expiresAt) <= new Date()) {
      localStorage.removeItem(STORAGE_KEY)
      return null
    }
    return auth
  } catch {
    return null
  }
}

export function saveAuth(auth) {
  localStorage.setItem(STORAGE_KEY, JSON.stringify(auth))
}

export function clearAuth() {
  localStorage.removeItem(STORAGE_KEY)
}

export class ApiError extends Error {
  constructor(status, message, fieldErrors) {
    super(message)
    this.status = status
    this.fieldErrors = fieldErrors
  }
}

async function request(path, { method = 'GET', body } = {}) {
  const auth = loadAuth()
  const headers = {}
  if (body !== undefined) headers['Content-Type'] = 'application/json'
  if (auth) headers['Authorization'] = 'Bearer ' + auth.token

  let res
  try {
    res = await fetch(API_URL + path, {
      method,
      headers,
      body: body === undefined ? undefined : JSON.stringify(body),
    })
  } catch {
    throw new ApiError(0, 'Cannot reach the backend at ' + API_URL + '. Is it running?')
  }

  // Token expired or invalid: go back to the login page
  if (res.status === 401 && path !== '/api/auth/login') {
    clearAuth()
    window.location.assign('/login')
    throw new ApiError(401, 'Your session has expired. Please log in again.')
  }
  return res
}

async function readError(res) {
  let data = null
  try {
    data = await res.json()
  } catch {
    // not JSON
  }
  const fields = data && data.fieldErrors
  let message = (data && data.message) || res.statusText || 'Request failed'
  if (fields) {
    message += ': ' + Object.entries(fields).map(([k, v]) => k + ' ' + v).join(', ')
  }
  return new ApiError(res.status, message, fields)
}

/** JSON request. Returns the parsed body (or null for 204). Throws ApiError with the backend's message. */
export async function api(path, options) {
  const res = await request(path, options)
  if (!res.ok) throw await readError(res)
  if (res.status === 204) return null
  const text = await res.text()
  return text ? JSON.parse(text) : null
}

/** Downloads a file (CSV export) using the login token. */
export async function download(path, fallbackName) {
  const res = await request(path)
  if (!res.ok) throw await readError(res)
  const disposition = res.headers.get('Content-Disposition') || ''
  const match = disposition.match(/filename="?([^"]+)"?/)
  const blob = await res.blob()
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = match ? match[1] : fallbackName
  document.body.appendChild(a)
  a.click()
  a.remove()
  URL.revokeObjectURL(url)
}

/** Builds "?a=1&b=2", skipping empty values. */
export function qs(params) {
  const p = new URLSearchParams()
  Object.entries(params).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') p.set(k, v)
  })
  const s = p.toString()
  return s ? '?' + s : ''
}
