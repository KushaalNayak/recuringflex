import React, { createContext, useState, useContext } from 'react'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      return JSON.parse(localStorage.getItem('user'))
    } catch {
      return null
    }
  })
  const [token, setToken] = useState(() => localStorage.getItem('token'))

  const login = (userData, tokenData) => {
    const rawId = userData?.userId ?? userData?.id
    const resolvedId = rawId != null ? (Number(rawId) || rawId) : null
    const normalizedUser = {
      ...userData,
      id: resolvedId,
      userId: resolvedId
    }
    localStorage.setItem('user', JSON.stringify(normalizedUser))
    localStorage.setItem('token', tokenData)
    setUser(normalizedUser)
    setToken(tokenData)
  }

  const logout = () => {
    localStorage.removeItem('user')
    localStorage.removeItem('token')
    setUser(null)
    setToken(null)
  }

  return (
    <AuthContext.Provider value={{ user, token, login, logout }}>
      {children}
    </AuthContext.Provider>
  )
}

export const useAuth = () => useContext(AuthContext)