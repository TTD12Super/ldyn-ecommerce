import { useMutation } from '@tanstack/react-query'
import { useState } from 'react'
import { Link, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { AuthRequestError, resetPassword } from '../features/auth/api'
import { usePageTitle } from '../hooks/usePageTitle'
import { AuthFrame, PasswordField } from './LoginPage'

export function ResetPasswordPage() {
  const { t } = useTranslation(); usePageTitle(t('authResetDocumentTitle')); const [params] = useSearchParams(); const token = params.get('token') ?? ''; const [password, setPassword] = useState(''); const [confirmation, setConfirmation] = useState(''); const [error, setError] = useState(''); const [complete, setComplete] = useState(false)
  const mutation = useMutation({ mutationFn: () => resetPassword(token, password), onSuccess: () => setComplete(true), onError: errorValue => setError(errorValue instanceof AuthRequestError && errorValue.code === 'VALIDATION_FAILED' ? t('authPasswordPolicy') : t('authResetInvalid')) })
  return <AuthFrame title={t('authResetTitle')} intro={t('authResetIntro')}>
    {!token ? <div className="auth-error" role="alert">{t('authResetInvalid')}</div> : complete ? <div className="auth-success" role="status"><p>{t('authResetSuccess')}</p><Link className="button button-primary" to="/login">{t('authBackToLogin')}</Link></div> : <form className="auth-form" onSubmit={event => { event.preventDefault(); setError(''); if (password !== confirmation) { setError(t('authPasswordsDoNotMatch')); return } mutation.mutate() }}>
      <PasswordField id="reset-password" label={t('authNewPassword')} autoComplete="new-password" value={password} onChange={setPassword} />
      <PasswordField id="reset-password-confirm" label={t('authConfirmPassword')} autoComplete="new-password" value={confirmation} onChange={setConfirmation} />
      <p className="auth-hint">{t('authPasswordPolicy')}</p>
      {error && <p className="auth-error" role="alert">{error}</p>}
      <button className="button button-primary" type="submit" disabled={mutation.isPending}>{mutation.isPending ? t('authResetting') : t('authResetAction')}</button>
    </form>}
  </AuthFrame>
}
