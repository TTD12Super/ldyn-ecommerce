import type { ReactNode } from 'react'
import { Navigate, useLocation } from 'react-router'
import { useTranslation } from 'react-i18next'
import { useCurrentUser } from './session'

export function RequireAuth({ children }: { children: ReactNode }) {
  const { t } = useTranslation()
  const location = useLocation()
  const current = useCurrentUser()
  if (current.isPending) return <section className="auth-page"><p role="status">{t('authCheckingSession')}</p></section>
  if (current.isError || !current.data) {
    const returnTo = `${location.pathname}${location.search}${location.hash}`
    return <Navigate replace to={`/login?returnTo=${encodeURIComponent(returnTo)}`} />
  }
  return children
}
