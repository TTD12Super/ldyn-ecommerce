import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { usePageTitle } from '../hooks/usePageTitle'

type AdminIdentity = { id: string; email: string; roles: string[] }
class AdminAccessError extends Error {
  readonly status: number
  constructor(status: number) { super('Admin access failed'); this.status = status }
}

async function loadAdmin(signal: AbortSignal): Promise<AdminIdentity> {
  const response = await fetch('/api/v1/admin/me', { credentials: 'include', cache: 'no-store', signal })
  if (!response.ok) throw new AdminAccessError(response.status)
  const data: unknown = await response.json()
  if (typeof data !== 'object' || data === null || !('id' in data) || typeof data.id !== 'string'
    || !('email' in data) || typeof data.email !== 'string' || !('roles' in data)
    || !Array.isArray(data.roles) || !data.roles.every((role: unknown) => typeof role === 'string')
    || !data.roles.includes('ADMIN')) throw new AdminAccessError(503)
  return { id: data.id, email: data.email, roles: data.roles }
}

export function AdminPage() {
  const { t } = useTranslation()
  usePageTitle(t('adminDocumentTitle'))
  const identity = useQuery({
    queryKey: ['admin-identity'], queryFn: ({ signal }) => loadAdmin(signal),
    retry: false, gcTime: 0, staleTime: 0, refetchOnMount: 'always',
  })
  if (identity.isPending) return <p role="status">{t('adminLoading')}</p>
  if (identity.isError) {
    const status = identity.error instanceof AdminAccessError ? identity.error.status : 503
    return <section aria-labelledby="admin-denied">
      <h1 id="admin-denied">{t(status === 401 ? 'adminSignInRequired' : status === 403 ? 'adminDenied' : 'adminUnavailable')}</h1>
      <Link to="/">{t('backToHome')}</Link>
    </section>
  }
  return <section aria-labelledby="admin-title">
    <h1 id="admin-title">LDYN Admin</h1>
    <p>{t('adminSignedIn', { email: identity.data.email })}</p>
  </section>
}
