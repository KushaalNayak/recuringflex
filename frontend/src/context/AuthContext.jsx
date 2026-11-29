import React, { createContext, useState, useContext } from 'react'

const AuthContext = createContext(null)

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    try {
      const u = JSON.parse(localStorage.getItem('user'))
      if (!u) return null
      const storedToken = localStorage.getItem('token')
      if (storedToken && (!u.id || !u.userId)) {
        try {
          let payload = storedToken.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
          while (payload.length % 4) payload += '='
          const claims = JSON.parse(atob(payload))
          const subId = claims.sub ? (Number(claims.sub) || claims.sub) : null
          if (subId) {
            u.id = u.id || subId
            u.userId = u.userId || subId
          }
          if (claims.role) {
            u.role = claims.role
          }
          localStorage.setItem('user', JSON.stringify(u))
        } catch {}
      }
      return u
    } catch {
      return null
    }
  })
  const [token, setToken] = useState(() => localStorage.getItem('token'))

  const login = (userData, tokenData) => {
    let rawId = userData?.userId ?? userData?.id
    let role = userData?.role || 'ADMIN'
    if (tokenData) {
      try {
        let payload = tokenData.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
        while (payload.length % 4) payload += '='
        const claims = JSON.parse(atob(payload))
        if (!rawId && claims.sub) {
          rawId = Number(claims.sub) || claims.sub
        }
        if (claims.role) {
          role = claims.role
        }
      } catch {}
    }
    const resolvedId = rawId != null ? (Number(rawId) || rawId) : null
    const normalizedUser = {
      ...userData,
      id: resolvedId,
      userId: resolvedId,
      role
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