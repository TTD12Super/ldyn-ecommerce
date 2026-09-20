import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { usePageTitle } from '../hooks/usePageTitle'

export function HomePage() {
  const { t } = useTranslation()
  usePageTitle(t('homeDocumentTitle'))

  return (
    <section className="home-page" aria-labelledby="home-title">
      <div className="home-hero">
        <div className="home-hero-copy">
          <p className="eyebrow"><span aria-hidden="true">✦</span> {t('siteDescription')}</p>
          <h1 id="home-title">{t('homeTitle')}</h1>
          <p className="intro-note">{t('homeNote')}</p>
          <div className="home-actions"><Link className="button button-primary" to="/products">{t('catalogExplore')} <span aria-hidden="true">→</span></Link>
            <Link className="text-link" to="/products">{t('homeDiscover')} <span aria-hidden="true">↗</span></Link></div>
        </div>
        <div className="home-hero-art" aria-label={t('homeArtLabel')} role="img">
          <div className="jade-orb jade-orb-large" aria-hidden="true" /><div className="jade-orb jade-orb-small" aria-hidden="true" />
          <div className="hero-art-caption"><span>LDYN / 01</span><span>{t('homeArtCaption')}</span></div>
        </div>
      </div>
      <div className="home-editorial">
        <div className="section-heading"><p className="eyebrow">01 / {t('homeCollectionEyebrow')}</p><h2>{t('homeCollectionTitle')}</h2></div>
        <p>{t('homeCollectionNote')}</p><Link className="text-link" to="/products">{t('homeDiscover')} <span aria-hidden="true">→</span></Link>
      </div>
      <div className="home-signature"><span className="intro-mark" aria-hidden="true">◇</span><p>{t('openingNote')}</p></div>
    </section>
  )
}
