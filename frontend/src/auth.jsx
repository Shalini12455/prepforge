import { createContext, useCallback, useContext, useEffect, useState } from 'react'
import { api, token } from './api.js'

const AuthContext = createContext(null)
export const useAuth = () => useContext(AuthContext)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(() => Boolean(token.get()))
  const [error, setError] = useState('')

  const load = useCallback(async () => {
    if (!token.get()) return setLoading(false)
    setLoading(true)
    setError('')
    try {
      setUser(await api('/api/auth/me'))
    } catch (e) {
      // A 401 already cleared the token. Other errors keep the user signed in.
      if (e.status !== 401) setError(e.message)
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    load()
    const expired = () => setUser(null)
    window.addEventListener('session-expired', expired)
    return () => window.removeEventListener('session-expired', expired)
  }, [load])

  async function signIn(mode, form) {
    const data = await api(`/api/auth/${mode}`, { method: 'POST', body: form })
    token.set(data.token)
    setUser(data.user)
  }

  function signOut() {
    token.clear()
    setUser(null)
  }

  return (
    <AuthContext.Provider value={{ user, loading, error, retry: load, signIn, signOut }}>
      {children}
    </AuthContext.Provider>
  )
}
