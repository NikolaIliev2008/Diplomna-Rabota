import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import App from './App'
import { fakeBackend, requestsTo } from './test/fakeBackend'

describe('App', () => {
  it('logs in, shows the inventory and logs out again', async () => {
    let loggedIn = false
    const fetchMock = fakeBackend({
      'GET /api/auth/me': () => (loggedIn ? { body: { username: 'employee', role: 'EMPLOYEE' } } : { status: 401 }),
      'POST /api/auth/login': () => {
        loggedIn = true
        return { status: 204 }
      },
      'POST /api/auth/logout': () => {
        loggedIn = false
        return { status: 204 }
      },
      'GET /api/warehouses': { body: [{ id: 1, code: 'SOF', name: 'Sofia Warehouse' }] },
      'GET /api/warehouses/SOF/stock': { body: [] },
    })
    render(<App />)

    await userEvent.type(await screen.findByLabelText('Username'), 'employee')
    await userEvent.type(screen.getByLabelText('Password'), 'employee-demo')
    await userEvent.click(screen.getByRole('button', { name: 'Sign in' }))

    expect(await screen.findByRole('heading', { name: 'Inventory' })).toBeInTheDocument()
    expect(screen.getByText('employee')).toBeInTheDocument()
    expect(screen.getByText('Employee')).toBeInTheDocument()

    await userEvent.click(screen.getByRole('button', { name: 'Log out' }))

    expect(await screen.findByRole('button', { name: 'Sign in' })).toBeInTheDocument()
    expect(requestsTo(fetchMock, 'POST', '/api/auth/logout')).toHaveLength(1)
  })

  it('skips the login form when the session is still valid', async () => {
    fakeBackend({
      'GET /api/auth/me': { body: { username: 'admin', role: 'ADMIN' } },
      'GET /api/warehouses': { body: [] },
    })
    render(<App />)

    expect(await screen.findByText('Administrator')).toBeInTheDocument()
    expect(screen.queryByLabelText('Password')).not.toBeInTheDocument()
  })

  it('says the server is unavailable instead of asking for a password', async () => {
    let backendUp = false
    fakeBackend({
      'GET /api/auth/me': () => (backendUp ? { status: 401 } : { status: 503 }),
    })
    render(<App />)

    expect(await screen.findByRole('alert')).toHaveTextContent('The server is unavailable')
    expect(screen.queryByLabelText('Password')).not.toBeInTheDocument()

    backendUp = true
    await userEvent.click(screen.getByRole('button', { name: 'Try again' }))

    expect(await screen.findByLabelText('Password')).toBeInTheDocument()
  })

  it('treats a lost connection as an unavailable server, not as logged out', async () => {
    fakeBackend({
      'GET /api/auth/me': () => {
        throw new TypeError('Failed to fetch')
      },
    })
    render(<App />)

    expect(await screen.findByRole('alert')).toHaveTextContent('The server is unavailable')
    expect(screen.queryByLabelText('Password')).not.toBeInTheDocument()
  })
})
