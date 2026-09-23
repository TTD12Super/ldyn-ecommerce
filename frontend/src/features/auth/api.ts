export interface Customer {
  id: string
  email: string
  emailVerified: boolean
  createdAt: string
}

export class AuthRequestError extends Error {
  readonly status: number
  readonly code: string | undefined
  constructor(status: number, code?: string) {
    super('Authentication request failed')
    this.status = status
    this.code = code
  }
}

function record(value: unknown): value is Record<string, unknown> { return typeof value === 'object' && value !== null }
function customer(value: unknown): Customer {
  if (!record(value) || typeof value.id !== 'string' || typeof value.email !== 'string'
    || typeof value.emailVerified !== 'boolean' || typeof value.createdAt !== 'string') throw new AuthRequestError(502)
  return value as unknown as Customer
}

async function response(path: string, init?: RequestInit): Promise<unknown> {
  const result = await fetch(path, { credentials: 'include', cache: 'no-store', ...init })
  if (!result.ok) {
    let code: string | undefined
    try {
      const body = await result.json() as { code?: unknown }
      if (typeof body.code === 'string') code = body.code
    } catch { /* sanitized status is enough */ }
    throw new AuthRequestError(result.status, code)
  }
  return result.status === 204 ? undefined : result.json()
}

async function csrf(): Promise<{ headerName: string; token: string }> {
  const value = await response('/api/v1/auth/csrf')
  if (!record(value) || typeof value.headerName !== 'string' || typeof value.token !== 'string' || value.token.length < 16) {
    throw new AuthRequestError(502)
  }
  return { headerName: value.headerName, token: value.token }
}

async function mutate(path: string, body: unknown): Promise<unknown> {
  const token = await csrf()
  return response(path, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', [token.headerName]: token.token },
    body: JSON.stringify(body),
  })
}

export async function loadCurrentUser(signal?: AbortSignal): Promise<Customer | null> {
  try {
    const init: RequestInit = {}
    if (signal) init.signal = signal
    return customer(await response('/api/v1/users/me', init))
  } catch (error) {
    if (error instanceof AuthRequestError && error.status === 401) return null
    throw error
  }
}

export async function login(email: string, password: string): Promise<Customer> {
  return customer(await mutate('/api/v1/auth/login', { email, password }))
}

export async function register(email: string, password: string): Promise<Customer> {
  return customer(await mutate('/api/v1/auth/register', { email, password }))
}

export async function requestEmailVerification(email: string): Promise<void> {
  await mutate('/api/v1/auth/email-verification/request', { email })
}

export async function confirmEmailVerification(token: string): Promise<void> {
  await mutate('/api/v1/auth/email-verification/confirm', { token })
}

export async function logout(): Promise<void> { await mutate('/api/v1/auth/logout', {}) as void }

export async function requestPasswordReset(email: string): Promise<void> {
  await mutate('/api/v1/auth/password-reset/request', { email })
}

export async function resetPassword(token: string, newPassword: string): Promise<void> {
  await mutate('/api/v1/auth/password-reset/confirm', { token, newPassword })
}
