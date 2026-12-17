import { useCallback, useEffect, useState } from 'react'
import { isUnauthorized } from './api'
import { fetchCurrentUser, logout } from './endpoints'
import { Header } from './components/Header'
import { InventoryPage } from './pages/InventoryPage'
import { LoginPage } from './pages/LoginPage'
import type { CurrentUser } from './types'

type Session =
  | { status: 'loading' }
  | { status: 'unavailable' }
  | { status: 'anonymous' }
  | { status: 'signed-in'; user: CurrentUser }

export default function App() {
  const [session, setSession] = useState<Session>({ status: 'loading' })

  const checkSession = useCallback(() => {
    fetchCurrentUser()
      .then((user) => setSession({ status: 'signed-in', user }))
      .catch((failure: unknown) => setSession(isUnauthorized(failure) ? { status: 'anonymous' } : { status: 'unavailable' }))
  }, [])

  useEffect(() => {
    checkSession()
  }, [checkSession])

  const handleSessionExpired = useCallback(() => setSession({ status: 'anonymous' }), [])

  function handleRetry() {
    setSession({ status: 'loading' })
    checkSession()
  }

  async function handleLogout() {
    await logout().catch(() => undefined)
    setSession({ status: 'anonymous' })
  }

  if (session.status === 'loading') {
    return <p className="centered muted">Loading…</p>
  }

  if (session.status === 'unavailable') {
    return (
      <div className="login-screen">
        <div className="card login-card">
          <h1>WareMind</h1>
          <p className="error" role="alert">
            The server is unavailable, try again later
          </p>
          <button type="button" className="primary" onClick={handleRetry}>
            Try again
          </button>
        </div>
      </div>
    )
  }

  if (session.status === 'anonymous') {
    return <LoginPage onLoggedIn={(user) => setSession({ status: 'signed-in', user })} />
  }

  return (
    <>
      <Header user={session.user} onLogout={handleLogout} />
      <main className="content">
        <InventoryPage onSessionExpired={handleSessionExpired} />
      </main>
    </>
  )
}
