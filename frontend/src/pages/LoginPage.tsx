import { useEffect, useState, type FormEvent } from 'react'
import { fetchCurrentUser, fetchLoginOptions, login } from '../endpoints'
import type { CurrentUser } from '../types'

interface LoginPageProps {
  onLoggedIn: (user: CurrentUser) => void
}

const GOOGLE_ERRORS: Record<string, string> = {
  not_registered: 'This Google account is not linked to a WareMind user. Ask an admin to add your email.',
  unverified_email: 'Your Google email address is not verified',
  disabled: 'Account is disabled',
  locked: 'Account is locked after too many wrong passwords, try again later',
}

function googleErrorFromUrl(): string | null {
  const code = new URLSearchParams(window.location.search).get('googleError')
  if (code === null) {
    return null
  }
  return Object.hasOwn(GOOGLE_ERRORS, code) ? GOOGLE_ERRORS[code] : 'Google sign-in failed, please try again'
}

export function LoginPage({ onLoggedIn }: LoginPageProps) {
  const [username, setUsername] = useState('')
  const [password, setPassword] = useState('')
  const [error, setError] = useState<string | null>(googleErrorFromUrl)
  const [submitting, setSubmitting] = useState(false)
  const [googleEnabled, setGoogleEnabled] = useState(false)

  useEffect(() => {
    if (window.location.search) {
      window.history.replaceState(null, '', window.location.pathname)
    }
    let current = true
    fetchLoginOptions()
      .then((options) => {
        if (current) {
          setGoogleEnabled(options.google)
        }
      })
      .catch(() => undefined)
    return () => {
      current = false
    }
  }, [])

  async function handleSubmit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault()
    setSubmitting(true)
    setError(null)
    try {
      await login(username, password)
      onLoggedIn(await fetchCurrentUser())
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Login failed')
      setPassword('')
      setSubmitting(false)
    }
  }

  return (
    <div className="login-screen">
      <form className="card login-card" onSubmit={handleSubmit}>
        <h1>WareMind</h1>
        <p className="muted">Sign in to manage stock, orders and deliveries.</p>

        <label htmlFor="username">Username</label>
        <input
          id="username"
          autoComplete="username"
          value={username}
          onChange={(event) => setUsername(event.target.value)}
          required
          autoFocus
        />

        <label htmlFor="password">Password</label>
        <input
          id="password"
          type="password"
          autoComplete="current-password"
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          required
        />

        {error && (
          <p className="error" role="alert">
            {error}
          </p>
        )}

        <button type="submit" className="primary" disabled={submitting}>
          {submitting ? 'Signing in…' : 'Sign in'}
        </button>

        {googleEnabled && (
          <a className="google-button" href="/oauth2/authorization/google">
            Sign in with Google
          </a>
        )}
      </form>
    </div>
  )
}
