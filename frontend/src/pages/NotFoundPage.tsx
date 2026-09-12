import { Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { usePageTitle } from '../hooks/usePageTitle'

export function NotFoundPage() {
  const { t } = useTranslation()
  usePageTitle(t('notFoundDocumentTitle'))

  return (
    <section className="not-found" aria-labelledby="not-found-title">
      <p className="eyebrow">404</p>
      <h1 id="not-found-title">{t('notFoundTitle')}</h1>
      <p className="intro-note">{t('notFoundDescription')}</p>
      <Link className="return-link" to="/">{t('backToHome')}</Link>
    </section>
  )
}
