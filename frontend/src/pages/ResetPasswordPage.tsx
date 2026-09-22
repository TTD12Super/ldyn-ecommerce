import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { AuthRequestError, resetPassword } from '../features/auth/api'
import { usePageTitle } from '../hooks/usePageTitle'
import { AuthFrame } from './LoginPage'

export function ResetPasswordPage() {
  const { t } = useTranslation(); usePageTitle(t('authResetDocumentTitle')); const [params] = useSearchParams(); const token = params.get('token') ?? ''; const [password, setPassword] = useState(''); const [confirmation, setConfirmation] = useState(''); const [error, setError] = useState(''); const [complete, setComplete] = useState(false)
  const mutation = useMutation({ mutationFn: () => resetPassword(token, password), onSuccess: () => setComplete(true), onError: errorValue => setError(errorValue instanceof AuthRequestError && errorValue.code === 'VALIDATION_FAILED' ? t('authPasswordPolicy') : t('authResetInvalid')) })
  return <AuthFrame title={t('authResetTitle')} intro={t('authResetIntro')}>
    {!token ? <div className="auth-error" role="alert">{t('authResetInvalid')}</div> : complete ? <div className="auth-success" role="status"><p>{t('authResetSuccess')}</p><Link className="button button-primary" to="/login">{t('authBackToLogin')}</Link></div> : <form className="auth-form" onSubmit={event => { event.preventDefault(); setError(''); if (password !== confirmation) { setError(t('authPasswordsDoNotMatch')); return } mutation.mutate() }}>
      <label><span>{t('authNewPassword')}</span><input type="password" autoComplete="new-password" minLength={8} required value={password} onChange={event => setPassword(event.currentTarget.value)} /></label>
      <label><span>{t('authConfirmPassword')}</span><input type="password" autoComplete="new-password" minLength={8} required value={confirmation} onChange={event => setConfirmation(event.currentTarget.value)} /></label>
      <p className="auth-hint">{t('authPasswordPolicy')}</p>
      {error && <p className="auth-error" role="alert">{error}</p>}
      <button className="button button-primary" type="submit" disabled={mutation.isPending}>{mutation.isPending ? t('authResetting') : t('authResetAction')}</button>
    </form>}
  </AuthFrame>
}
