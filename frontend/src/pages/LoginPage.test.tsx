import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { fakeBackend, requestsTo } from '../test/fakeBackend'
import { LoginPage } from './LoginPage'

async function signIn(username: string, password: string) {
  await userEvent.type(screen.getByLabelText('Username'), username)
  await userEvent.type(screen.getByLabelText('Password'), password)
  await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))
}

describe('LoginPage', () => {
  it('passes the logged-in user on after a successful login', async () => {
    fakeBackend({
      'POST /api/auth/login': { status: 204 },
      'GET /api/auth/me': { body: { username: 'manager', role: 'MANAGER' } },
    })
    const onLoggedIn = vi.fn()
    render(<LoginPage onLoggedIn={onLoggedIn} />)

    await signIn('manager', 'manager-demo')

    expect(onLoggedIn).toHaveBeenCalledWith({ username: 'manager', role: 'MANAGER' })
  })

  it('shows the reason from the backend and clears the password', async () => {
    fakeBackend({
      'POST /api/auth/login': {
        status: 401,
        body: { detail: 'Account is locked after too many wrong passwords, try again later' },
      },
    })
    const onLoggedIn = vi.fn()
    render(<LoginPage onLoggedIn={onLoggedIn} />)

    await signIn('manager', 'wrong-password')

    expect(await screen.findByRole('alert')).toHaveTextContent('Account is locked')
    expect(screen.getByLabelText('Password')).toHaveValue('')
    expect(screen.getByRole('button', { name: 'Sign in' })).toBeEnabled()
    expect(onLoggedIn).not.toHaveBeenCalled()
  })

  it('shows the Google button only when the backend has Google turned on', async () => {
    fakeBackend({ 'GET /api/auth/login-options': { body: { google: true } } })
    render(<LoginPage onLoggedIn={vi.fn()} />)

    expect(await screen.findByRole('link', { name: 'Sign in with Google' })).toHaveAttribute(
      'href',
      '/oauth2/authorization/google',
    )
  })

  it('hides the Google button when Google is off', async () => {
    const fetchMock = fakeBackend({ 'GET /api/auth/login-options': { body: { google: false } } })
    render(<LoginPage onLoggedIn={vi.fn()} />)

    await vi.waitFor(() => expect(requestsTo(fetchMock, 'GET', '/api/auth/login-options')).toHaveLength(1))
    expect(screen.queryByRole('link', { name: 'Sign in with Google' })).not.toBeInTheDocument()
  })

  it('explains why Google sign-in failed and cleans the address bar', () => {
    fakeBackend({})
    window.history.replaceState(null, '', '/?googleError=not_registered')
    render(<LoginPage onLoggedIn={vi.fn()} />)

    expect(screen.getByRole('alert')).toHaveTextContent('not linked to a WareMind user')
    expect(window.location.search).toBe('')
  })

  it('shows a general message for an unknown Google error code', () => {
    fakeBackend({})
    window.history.replaceState(null, '', '/?googleError=constructor')
    render(<LoginPage onLoggedIn={vi.fn()} />)

    expect(screen.getByRole('alert')).toHaveTextContent('Google sign-in failed, please try again')
  })
})
