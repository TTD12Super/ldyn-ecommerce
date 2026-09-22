import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { AuthRequestError, register } from '../features/auth/api'
import { safeReturnTo } from '../features/auth/returnTo'
import { usePageTitle } from '../hooks/usePageTitle'
import { AuthFrame } from './LoginPage'

export function RegisterPage() {
  const { t } = useTranslation(); usePageTitle(t('authRegisterDocumentTitle')); const navigate = useNavigate(); const [params] = useSearchParams()
  const [email, setEmail] = useState(''); const [password, setPassword] = useState(''); const [error, setError] = useState('')
  const returnTo = safeReturnTo(params.get('returnTo'))
  const mutation = useMutation({ mutationFn: () => register(email, password), onSuccess: () => navigate(`/login?registered=1&email=${encodeURIComponent(email)}${returnTo !== '/' ? `&returnTo=${encodeURIComponent(returnTo)}` : ''}`, { replace: true }), onError: value => setError(value instanceof AuthRequestError && value.code === 'IDENTITY_CONFLICT' ? t('authDuplicateAccount') : value instanceof AuthRequestError && value.code === 'VALIDATION_FAILED' ? t('authPasswordPolicy') : t('authGenericError')) })
  return <AuthFrame title={t('authRegisterTitle')} intro={t('authRegisterIntro')}>
    <form className="auth-form" onSubmit={event => { event.preventDefault(); setError(''); mutation.mutate() }}>
      <label><span>{t('authEmail')}</span><input type="email" autoComplete="email" required value={email} onChange={event => setEmail(event.currentTarget.value)} /></label>
      <label><span>{t('authPassword')}</span><input type="password" autoComplete="new-password" minLength={8} required value={password} onChange={event => setPassword(event.currentTarget.value)} /></label>
      <p className="auth-hint">{t('authPasswordPolicy')}</p>
      {error && <p className="auth-error" role="alert">{error}</p>}
      <button className="button button-primary" type="submit" disabled={mutation.isPending}>{mutation.isPending ? t('authRegistering') : t('authRegisterAction')}</button>
    </form>
    <div className="auth-links"><span>{t('authAlreadyAccount')}</span><Link to={`/login${returnTo !== '/' ? `?returnTo=${encodeURIComponent(returnTo)}` : ''}`}>{t('authLoginAction')}</Link></div>
  </AuthFrame>
}
