import axios from 'axios'

const configuredBaseUrl = (import.meta.env.VITE_API_URL || '/api').replace(/\/+$/, '')
const baseURL = configuredBaseUrl.endsWith('/api') ? configuredBaseUrl : `${configuredBaseUrl}/api`

const api = axios.create({ baseURL })

const isTokenExpired = (token) => {
  try {
    let payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/')
    while (payload.length % 4) payload += '='
    const claims = JSON.parse(atob(payload))
    return !claims.exp || Date.now() >= claims.exp * 1000
  } catch {
    return true
  }
}

api.interceptors.request.use((config) => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

api.interceptors.response.use(
  (response) => response,
  (error) => {
    const token = localStorage.getItem('token')
    if (error.response?.status === 401 && error.config?.method !== 'options' && (!token || isTokenExpired(token))) {
      localStorage.removeItem('token')
      localStorage.removeItem('user')
      if (window.location.pathname !== '/login' && !window.location.pathname.startsWith('/login')) {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  }
)

export default api