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
      <label htmlFor="login-email"><span>{t('authEmail')}</span><input id="login-email" type="email" autoComplete="email" required value={email} onChange={event => setEmail(event.currentTarget.value)} /></label>
      <PasswordField id="login-password" label={t('authPassword')} autoComplete="current-password" value={password} onChange={setPassword} />
      {error && <p className="auth-error" id="login-error" role="alert">{error}</p>}
      <button className="button button-primary" type="submit" disabled={mutation.isPending}>{mutation.isPending ? t('authSigningIn') : t('authLoginAction')}</button>
    </form>
    <div className="auth-links"><Link to={`/forgot-password${email ? `?email=${encodeURIComponent(email)}` : ''}`}>{t('authForgotPassword')}</Link><span>{t('authNoAccount')}</span><Link to={`/register${returnTo !== '/' ? `?returnTo=${encodeURIComponent(returnTo)}` : ''}`}>{t('authRegisterAction')}</Link></div>
  </AuthFrame>
}

export function AuthFrame({ title, intro, children }: { title: string; intro: string; children: ReactNode }) {
  const { t } = useTranslation()
  return <section className="auth-page" aria-labelledby="auth-title"><div className="auth-layout"><aside className="auth-visual"><img src="/images/jade-bangle-editorial-green-19.png" alt="" /><div className="auth-visual-copy"><span className="auth-mark">LDYN / ACCOUNT</span><p>{t('authVisualCopy')}</p></div></aside><div className="auth-panel"><p className="eyebrow">LDYN / account</p><h1 id="auth-title">{title}</h1><p className="auth-intro">{intro}</p>{children}</div></div></section>
}

export function PasswordField({ id, label, autoComplete, value, onChange }: { id: string; label: string; autoComplete: string; value: string; onChange: (value: string) => void }) {
  const { t } = useTranslation()
  const [visible, setVisible] = useState(false)
  return <label className="password-field" htmlFor={id}><span>{label}</span><span className="password-control"><input id={id} type={visible ? 'text' : 'password'} autoComplete={autoComplete} required value={value} onChange={event => onChange(event.currentTarget.value)} /><button type="button" className="password-toggle" aria-label={visible ? t('authHidePassword') : t('authShowPassword')} aria-pressed={visible} onClick={() => setVisible(show => !show)}>{visible ? <EyeOffIcon /> : <EyeIcon />}</button></span></label>
}

function EyeIcon() { return <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round"><path d="M2.5 12s3.5-6 9.5-6 9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6Z" /><circle cx="12" cy="12" r="2.5" /></svg> }
function EyeOffIcon() { return <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round"><path d="m3 3 18 18M10.6 6.2A9.8 9.8 0 0 1 12 6c6 0 9.5 6 9.5 6a17 17 0 0 1-3.1 3.7M6.3 6.8C3.8 8.3 2.5 12 2.5 12s3.5 6 9.5 6c.5 0 1-.1 1.5-.1" /><path d="M9.9 9.9a3 3 0 0 0 4.2 4.2" /></svg> }
