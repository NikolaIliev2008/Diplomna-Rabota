import { useCallback, useEffect, useState } from 'react'
import { fetchCurrentUser, logout } from './endpoints'
import { Header } from './components/Header'
import { InventoryPage } from './pages/InventoryPage'
import { LoginPage } from './pages/LoginPage'
import type { CurrentUser } from './types'

type Session = { status: 'loading' } | { status: 'anonymous' } | { status: 'signed-in'; user: CurrentUser }

export default function App() {
  const [session, setSession] = useState<Session>({ status: 'loading' })

  useEffect(() => {
    fetchCurrentUser()
      .then((user) => setSession({ status: 'signed-in', user }))
      .catch(() => setSession({ status: 'anonymous' }))
  }, [])

  const handleSessionExpired = useCallback(() => setSession({ status: 'anonymous' }), [])

  async function handleLogout() {
    await logout().catch(() => undefined)
    setSession({ status: 'anonymous' })
  }

  if (session.status === 'loading') {
    return <p className="centered muted">Loading…</p>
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
