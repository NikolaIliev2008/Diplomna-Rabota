export class ApiError extends Error {
  readonly status: number

  constructor(status: number, message: string) {
    super(message)
    this.name = 'ApiError'
    this.status = status
  }
}

type RequestBody = { form: Record<string, string> } | { json: unknown }

const DEFAULT_MESSAGES: Record<number, string> = {
  401: 'Please log in again',
  403: 'You are not allowed to do this',
  404: 'Not found',
  503: 'The server is unavailable, try again later',
}

export async function apiGet<T>(path: string): Promise<T> {
  const response = await fetch(path, { headers: { Accept: 'application/json' } })
  return handle<T>(response)
}

export async function apiSend<T = void>(method: 'POST' | 'PUT' | 'DELETE', path: string, body?: RequestBody): Promise<T> {
  const headers: Record<string, string> = { 'X-XSRF-TOKEN': await csrfToken() }
  let payload: string | undefined
  if (body && 'form' in body) {
    headers['Content-Type'] = 'application/x-www-form-urlencoded'
    payload = new URLSearchParams(body.form).toString()
  } else if (body) {
    headers['Content-Type'] = 'application/json'
    payload = JSON.stringify(body.json)
  }
  const response = await fetch(path, { method, headers, body: payload })
  return handle<T>(response)
}

async function csrfToken(): Promise<string> {
  await fetch('/api/auth/csrf')
  return readCookie('XSRF-TOKEN') ?? ''
}

function readCookie(name: string): string | undefined {
  const cookie = document.cookie.split('; ').find((part) => part.startsWith(`${name}=`))
  return cookie ? decodeURIComponent(cookie.slice(name.length + 1)) : undefined
}

async function handle<T>(response: Response): Promise<T> {
  if (!response.ok) {
    throw new ApiError(response.status, await errorMessage(response))
  }
  if (response.status === 204) {
    return undefined as T
  }
  return (await response.json()) as T
}

async function errorMessage(response: Response): Promise<string> {
  const problem: unknown = await response.json().catch(() => null)
  if (problem && typeof problem === 'object' && 'detail' in problem && typeof problem.detail === 'string') {
    return problem.detail
  }
  return DEFAULT_MESSAGES[response.status] ?? `Request failed with status ${response.status}`
}
