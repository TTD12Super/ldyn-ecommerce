import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { usePageTitle } from '../hooks/usePageTitle'

export function HomePage() {
  const { t } = useTranslation()
  usePageTitle(t('homeDocumentTitle'))

  return (
    <section className="home-intro" aria-labelledby="home-title">
      <p className="eyebrow">{t('siteDescription')}</p>
      <div className="intro-mark" aria-hidden="true">◇</div>
      <h1 id="home-title">{t('homeTitle')}</h1>
      <p className="intro-note">{t('homeNote')}</p>
      <div className="intro-rule" aria-hidden="true" />
      <p className="opening-note">{t('openingNote')}</p>
      <Link className="return-link" to="/products">{t('catalogExplore')}</Link>
    </section>
  )
}
