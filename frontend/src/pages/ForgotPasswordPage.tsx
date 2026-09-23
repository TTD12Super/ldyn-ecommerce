import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { AuthRequestError, requestPasswordReset } from '../features/auth/api'
import { usePageTitle } from '../hooks/usePageTitle'
import { AuthFrame } from './LoginPage'

export function ForgotPasswordPage() {
  const { t } = useTranslation(); usePageTitle(t('authForgotDocumentTitle')); const [params] = useSearchParams(); const [email, setEmail] = useState(params.get('email') ?? ''); const [sent, setSent] = useState(false); const [error, setError] = useState('')
  const mutation = useMutation({ mutationFn: () => requestPasswordReset(email), onSuccess: () => setSent(true), onError: errorValue => setError(errorValue instanceof AuthRequestError && errorValue.status === 429 ? t('authRateLimited') : errorValue instanceof AuthRequestError && errorValue.code === 'EMAIL_DELIVERY_UNAVAILABLE' ? t('authEmailDeliveryUnavailable') : t('authGenericError')) })
  return <AuthFrame title={t('authForgotTitle')} intro={t('authForgotIntro')}>
    {sent ? <div className="auth-success" role="status"><p>{t('authForgotSuccess')}</p><Link className="button button-secondary" to="/login">{t('authBackToLogin')}</Link></div> : <form className="auth-form" onSubmit={event => { event.preventDefault(); setError(''); mutation.mutate() }}>
      <label><span>{t('authEmail')}</span><input type="email" autoComplete="email" required value={email} onChange={event => setEmail(event.currentTarget.value)} /></label>
      {error && <p className="auth-error" role="alert">{error}</p>}
      <button className="button button-primary" type="submit" disabled={mutation.isPending}>{mutation.isPending ? t('authSending') : t('authSendReset')}</button>
      <Link className="text-link" to="/login">{t('authBackToLogin')}</Link>
    </form>}
  </AuthFrame>
}
