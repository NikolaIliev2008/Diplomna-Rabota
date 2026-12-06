import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it, vi } from 'vitest'
import { fakeBackend } from '../test/fakeBackend'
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
})
