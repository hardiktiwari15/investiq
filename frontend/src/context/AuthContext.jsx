import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react'
import { AuthApi, getToken, setToken, setUnauthorizedHandler } from '../services/api'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null)
  const [loading, setLoading] = useState(!!getToken())

  const logout = useCallback(() => {
    setToken(null)
    setUser(null)
  }, [])

  useEffect(() => {
    setUnauthorizedHandler(logout)
    if (!getToken()) return
    AuthApi.me()
      .then(setUser)
      .catch(() => setToken(null))
      .finally(() => setLoading(false))
  }, [logout])

  const finish = (res) => {
    setToken(res.token)
    setUser(res.user)
    return res.user
  }
  const value = useMemo(
    () => ({
      user,
      loading,
      setUser,
      logout,
      login: (d) => AuthApi.login(d).then(finish),
      register: (d) => AuthApi.register(d).then(finish),
    }),
    [user, loading, logout],
  )
  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>
}

export const useAuth = () => useContext(AuthContext)
