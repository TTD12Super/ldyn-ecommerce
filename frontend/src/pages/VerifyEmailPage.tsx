import { useEffect, useRef, useState } from 'react'
import { useMutation } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { AuthRequestError, confirmEmailVerification, requestEmailVerification } from '../features/auth/api'
import { safeReturnTo } from '../features/auth/returnTo'
import { usePageTitle } from '../hooks/usePageTitle'
import { AuthFrame } from './LoginPage'

type VerificationState = 'pending' | 'verifying' | 'success' | 'invalid'

export function VerifyEmailPage() {
  const { t } = useTranslation()
  usePageTitle(t('authVerifyDocumentTitle'))
  const [params] = useSearchParams()
  const token = params.get('token') ?? ''
  const validToken = /^[A-Za-z0-9_-]{32,256}$/.test(token)
  const [email, setEmail] = useState(params.get('email') ?? '')
  const returnTo = safeReturnTo(params.get('returnTo'))
  const [state, setState] = useState<VerificationState>(token ? (validToken ? 'verifying' : 'invalid') : 'pending')
  const [error, setError] = useState('')
  const confirmedToken = useRef('')
  const confirm = useMutation({
    mutationFn: () => confirmEmailVerification(token),
    onSuccess: () => setState('success'),
    onError: () => { setState('invalid'); setError(t('authVerifyInvalid')) },
  })
  const resend = useMutation({
    mutationFn: () => requestEmailVerification(email.trim()),
    onSuccess: () => { setError(''); setState('pending') },
    onError: value => setError(value instanceof AuthRequestError && value.status === 429
      ? t('authRateLimited')
      : value instanceof AuthRequestError && value.code === 'EMAIL_DELIVERY_UNAVAILABLE'
        ? t('authEmailDeliveryUnavailable')
        : t('authVerifyResendError')),
  })

  useEffect(() => {
    if (!validToken || confirmedToken.current === token) return
    confirmedToken.current = token
    confirm.mutate()
    // The token is intentionally read once from the URL and never persisted.
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [validToken, token])

  if (state === 'success') {
    return <AuthFrame title={t('authVerifySuccessTitle')} intro={t('authVerifySuccessIntro')}>
      <div className="auth-success" role="status"><p>{t('authVerifySuccess')}</p><Link className="button button-primary" to={`/login${email ? `?email=${encodeURIComponent(email)}${returnTo !== '/' ? `&returnTo=${encodeURIComponent(returnTo)}` : ''}` : returnTo !== '/' ? `?returnTo=${encodeURIComponent(returnTo)}` : ''}`}>{t('authBackToLogin')}</Link></div>
    </AuthFrame>
  }

  const hasToken = Boolean(token)
  return <AuthFrame title={hasToken && state === 'invalid' ? t('authVerifyInvalidTitle') : t('authVerifyTitle')} intro={hasToken && state === 'invalid' ? t('authVerifyInvalidIntro') : t('authVerifyIntro')}>
    {state === 'verifying' ? <p className="auth-feedback" role="status" aria-live="polite">{t('authVerifying')}</p> : <>
      {!hasToken && <p className="auth-hint">{t('authVerifyPending')}</p>}
      {state === 'invalid' && <p className="auth-error" role="alert">{error || t('authVerifyInvalid')}</p>}
      <form className="auth-form auth-resend-form" onSubmit={event => { event.preventDefault(); setError(''); resend.mutate() }}>
        <label htmlFor="verify-email"><span>{t('authEmail')}</span><input id="verify-email" type="email" autoComplete="email" required value={email} onChange={event => setEmail(event.currentTarget.value)} /></label>
        {state !== 'invalid' && error && <p className="auth-error" role="alert">{error}</p>}
        <button className="button button-primary" type="submit" disabled={resend.isPending}>{resend.isPending ? t('authSending') : t('authResendVerification')}</button>
      </form>
      <div className="auth-links"><Link to={`/login${returnTo !== '/' ? `?returnTo=${encodeURIComponent(returnTo)}` : ''}`}>{t('authBackToLogin')}</Link><Link to="/register">{t('authRegisterAction')}</Link></div>
    </>}
  </AuthFrame>
}
