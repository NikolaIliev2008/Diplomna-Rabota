import { vi } from 'vitest'

export interface FakeResponse {
  status?: number
  body?: unknown
}

export type Routes = Record<string, FakeResponse | (() => FakeResponse | Promise<FakeResponse>)>

export function fakeBackend(routes: Routes) {
  const fetchMock = vi.fn(async (input: RequestInfo | URL, init?: RequestInit) => {
    const key = `${init?.method ?? 'GET'} ${String(input)}`
    if (key === 'GET /api/auth/csrf' && !(key in routes)) {
      document.cookie = 'XSRF-TOKEN=test-token'
      return new Response(null, { status: 204 })
    }
    const route = routes[key]
    if (!route) {
      return new Response(null, { status: 404 })
    }
    const { status = 200, body } = typeof route === 'function' ? await route() : route
    if (body === undefined) {
      return new Response(null, { status })
    }
    return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
  })
  vi.stubGlobal('fetch', fetchMock)
  return fetchMock
}

export function requestsTo(fetchMock: ReturnType<typeof fakeBackend>, method: string, path: string) {
  return fetchMock.mock.calls.filter(([input, init]) => String(input) === path && (init?.method ?? 'GET') === method)
}
