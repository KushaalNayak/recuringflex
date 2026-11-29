import React, { useEffect, useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { useAuth } from '../context/AuthContext.jsx'

export default function OAuthCallback() {
  const { login } = useAuth()
  const navigate = useNavigate()
  const [message, setMessage] = useState('Processing Google sign-in...')

  useEffect(() => {
    const query = new URLSearchParams(window.location.search)
    const fragment = new URLSearchParams(window.location.hash.replace(/^#/, ''))
    const token = fragment.get('token')
    const error = query.get('error')

    if (error || !token) {
      setMessage('Google sign-in failed. Please try again or use your username and password.')
      return
    }

    const rawId = fragment.get('userId')
    const userId = rawId != null ? (Number(rawId) || rawId) : null

    login({
      id: userId,
      userId: userId,
      username: fragment.get('username') || '',
      role: fragment.get('role') || 'ADMIN'
    }, token)
    window.history.replaceState(null, '', window.location.pathname)
    navigate('/app', { replace: true })
  }, [login, navigate])

  return (
    <div className="auth-wrapper">
      <div className="auth-card">
        <h1>Google sign-in</h1>
        <p className="subtitle">{message}</p>
        <Link to="/login" className="btn btn-primary btn-block">Back to sign in</Link>
      </div>
    </div>
  )
}
