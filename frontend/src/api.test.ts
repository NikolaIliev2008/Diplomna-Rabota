import { describe, expect, it } from 'vitest'
import { ApiError, apiGet, apiSend } from './api'
import { fakeBackend, requestsTo } from './test/fakeBackend'

describe('api', () => {
  it('sends the CSRF token from the cookie with every change', async () => {
    const fetchMock = fakeBackend({ 'PUT /api/things/1': { status: 204 } })

    await apiSend('PUT', '/api/things/1', { json: { name: 'Milk' } })

    const [, init] = requestsTo(fetchMock, 'PUT', '/api/things/1')[0]
    expect(init?.headers).toMatchObject({ 'X-XSRF-TOKEN': 'test-token', 'Content-Type': 'application/json' })
    expect(init?.body).toBe('{"name":"Milk"}')
  })

  it('sends login data as a form', async () => {
    const fetchMock = fakeBackend({ 'POST /api/auth/login': { status: 204 } })

    await apiSend('POST', '/api/auth/login', { form: { username: 'anna', password: 'p&ss word' } })

    const [, init] = requestsTo(fetchMock, 'POST', '/api/auth/login')[0]
    expect(init?.headers).toMatchObject({ 'Content-Type': 'application/x-www-form-urlencoded' })
    expect(init?.body).toBe('username=anna&password=p%26ss+word')
  })

  it('uses the detail of a problem response as the error message', async () => {
    fakeBackend({ 'GET /api/products/P-999': { status: 404, body: { title: 'Resource not found', detail: 'Product P-999 does not exist' } } })

    const error = await apiGet('/api/products/P-999').catch((failure: unknown) => failure)

    expect(error).toBeInstanceOf(ApiError)
    expect(error).toMatchObject({ status: 404, message: 'Product P-999 does not exist' })
  })

  it('falls back to a readable message when the error has no body', async () => {
    fakeBackend({ 'GET /api/users': { status: 403 } })

    await expect(apiGet('/api/users')).rejects.toThrow('You are not allowed to do this')
  })

  it('reuses the CSRF cookie instead of asking for a new token every time', async () => {
    document.cookie = 'XSRF-TOKEN=saved-token'
    const fetchMock = fakeBackend({ 'PUT /api/things/1': { status: 204 } })

    await apiSend('PUT', '/api/things/1', { json: {} })
    await apiSend('PUT', '/api/things/1', { json: {} })

    expect(requestsTo(fetchMock, 'GET', '/api/auth/csrf')).toHaveLength(0)
    expect(requestsTo(fetchMock, 'PUT', '/api/things/1')[1][1]?.headers).toMatchObject({ 'X-XSRF-TOKEN': 'saved-token' })
  })

  it('asks for a CSRF token when the cookie is missing', async () => {
    document.cookie = 'XSRF-TOKEN=; expires=Thu, 01 Jan 1970 00:00:00 GMT'
    const fetchMock = fakeBackend({ 'PUT /api/things/1': { status: 204 } })

    await apiSend('PUT', '/api/things/1', { json: {} })

    expect(requestsTo(fetchMock, 'GET', '/api/auth/csrf')).toHaveLength(1)
    expect(requestsTo(fetchMock, 'PUT', '/api/things/1')[0][1]?.headers).toMatchObject({ 'X-XSRF-TOKEN': 'test-token' })
  })

  it('turns a lost connection into a readable error', async () => {
    fakeBackend({
      'GET /api/users': () => {
        throw new TypeError('Failed to fetch')
      },
    })

    await expect(apiGet('/api/users')).rejects.toMatchObject({
      status: 0,
      message: 'The server is unavailable, try again later',
    })
  })
})
