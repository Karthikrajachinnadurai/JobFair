import { createContext, useContext, useState } from 'react'
import { api, clearAuth, loadAuth, saveAuth } from './api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [auth, setAuth] = useState(loadAuth)

  async function login(email, password) {
    const res = await api('/api/auth/login', { method: 'POST', body: { email, password } })
    saveAuth(res)
    setAuth(res)
    return res
  }

  function logout() {
    clearAuth()
    setAuth(null)
  }

  return <AuthContext.Provider value={{ auth, login, logout }}>{children}</AuthContext.Provider>
}

export function useAuth() {
  return useContext(AuthContext)
}

/** The first page for each role. */
export function homeFor(role) {
  if (role === 'ADMIN') return '/admin'
  if (role === 'HELPDESK') return '/helpdesk'
  if (role === 'COMPANY') return '/company'
  return '/login'
}
