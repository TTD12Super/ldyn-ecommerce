import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import type { ReactNode } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { login, AuthRequestError } from '../features/auth/api'
import { currentUserQueryKey } from '../features/auth/session'
import { safeReturnTo } from '../features/auth/returnTo'
import { usePageTitle } from '../hooks/usePageTitle'

export function LoginPage() {
  const { t } = useTranslation(); usePageTitle(t('authLoginDocumentTitle'))
  const navigate = useNavigate(); const client = useQueryClient(); const [params] = useSearchParams()
  const [email, setEmail] = useState(params.get('email') ?? ''); const [password, setPassword] = useState(''); const [error, setError] = useState('')
  const returnTo = safeReturnTo(params.get('returnTo'))
  const mutation = useMutation({
    mutationFn: () => login(email, password),
    onSuccess: user => { client.setQueryData(currentUserQueryKey, user); void client.invalidateQueries({ queryKey: ['cart'] }); void navigate(returnTo, { replace: true }) },
    onError: value => setError(value instanceof AuthRequestError && value.code === 'INVALID_CREDENTIALS' ? t('authInvalidCredentials') : t('authGenericError')),
  })
  return <AuthFrame title={t('authLoginTitle')} intro={params.get('registered') === '1' ? t('authRegistrationComplete') : t('authLoginIntro')}>
    <form className="auth-form" onSubmit={event => { event.preventDefault(); setError(''); mutation.mutate() }}>
      <label><span>{t('authEmail')}</span><input type="email" autoComplete="email" required value={email} onChange={event => setEmail(event.currentTarget.value)} /></label>
      <label><span>{t('authPassword')}</span><input type="password" autoComplete="current-password" required value={password} onChange={event => setPassword(event.currentTarget.value)} /></label>
      {error && <p className="auth-error" role="alert">{error}</p>}
      <button className="button button-primary" type="submit" disabled={mutation.isPending}>{mutation.isPending ? t('authSigningIn') : t('authLoginAction')}</button>
    </form>
    <div className="auth-links"><Link to={`/forgot-password${email ? `?email=${encodeURIComponent(email)}` : ''}`}>{t('authForgotPassword')}</Link><span>{t('authNoAccount')}</span><Link to={`/register${returnTo !== '/' ? `?returnTo=${encodeURIComponent(returnTo)}` : ''}`}>{t('authRegisterAction')}</Link></div>
  </AuthFrame>
}

export function AuthFrame({ title, intro, children }: { title: string; intro: string; children: ReactNode }) {
  return <section className="auth-page" aria-labelledby="auth-title"><div className="auth-panel"><p className="eyebrow">LDYN / account</p><h1 id="auth-title">{title}</h1><p className="auth-intro">{intro}</p>{children}</div></section>
}
