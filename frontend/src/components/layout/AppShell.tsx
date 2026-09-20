import { useEffect } from 'react'
import { Link, NavLink, Outlet } from 'react-router'
import { useTranslation } from 'react-i18next'
import { LanguageSelector } from '../ui/LanguageSelector'

export function AppShell() {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'vi'

  useEffect(() => {
    document.documentElement.lang = language
  }, [language])

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main-content">
        {t('skipToContent')}
      </a>
      <header className="site-header">
        <Link className="wordmark" to="/" aria-label="LDYN">
          LDYN<span className="wordmark-dot" aria-hidden="true">.</span>
        </Link>
        <div className="header-controls">
          <nav aria-label={t('navigationLabel')}>
            <NavLink className="nav-link" to="/" end>
              {t('homeLink')}
            </NavLink>
            <NavLink className="nav-link" to="/products">
              {t('catalogTitle')}
            </NavLink>
            <NavLink className="nav-link" to="/cart">{t('cartTitle')}</NavLink>
            <NavLink className="nav-link" to="/wishlist">{t('wishlistTitle')}</NavLink>
            <NavLink className="nav-link" to="/compare">{t('compareTitle')}</NavLink>
          </nav>
          <LanguageSelector />
        </div>
      </header>
      <main id="main-content" className="main-content" tabIndex={-1}>
        <Outlet />
      </main>
      <footer className="site-footer">
        <span className="footer-brand">LDYN</span>
        <span>{t('siteDescription')}</span>
      </footer>
    </div>
  )
}
