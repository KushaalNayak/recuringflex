import React from 'react'

function getAuthBaseUrl() {
  const configured = import.meta.env.VITE_API_URL
  if (!configured) return ''
  return configured.replace(/\/api\/?$/, '')
}

export default function GoogleSignInButton() {
  if (import.meta.env.VITE_GOOGLE_AUTH_ENABLED !== 'true') return null

  const handleClick = () => {
    window.location.href = `${getAuthBaseUrl()}/oauth2/authorization/google`
  }

  return (
    <button type="button" className="google-button" onClick={handleClick}>
      <svg width="18" height="18" viewBox="0 0 48 48" aria-hidden="true">
        <path fill="#EA4335" d="M24 9.5c3.5 0 6.7 1.2 9.2 3.6l6.9-6.9C35.8 2.3 30.3 0 24 0 14.6 0 6.5 5.4 2.6 13.3l8 6.2C12.3 13.9 17.7 9.5 24 9.5z" />
        <path fill="#4285F4" d="M46.1 24.6c0-1.6-.1-3.1-.4-4.6H24v9.1h12.4c-.5 2.9-2.1 5.3-4.6 7l7.4 5.7c4.3-4 6.9-9.9 6.9-17.2z" />
        <path fill="#FBBC05" d="M10.6 28.5a14.5 14.5 0 0 1 0-9l-8-6.2a24 24 0 0 0 0 21.4l8-6.2z" />
        <path fill="#34A853" d="M24 48c6.3 0 11.6-2.1 15.4-5.8l-7.4-5.7c-2 1.4-4.7 2.2-8 2.2-6.3 0-11.7-4.4-13.4-10.2l-8 6.2C6.5 42.6 14.6 48 24 48z" />
      </svg>
      Continue with Google
    </button>
  )
}
