import { useEffect, useState } from 'react'
import { Link, NavLink, Outlet } from 'react-router'
import { useTranslation } from 'react-i18next'
import { LanguageSelector } from '../ui/LanguageSelector'

export function AppShell() {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'vi'
  const [menuOpen, setMenuOpen] = useState(false)

  useEffect(() => {
    document.documentElement.lang = language
  }, [language])

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main-content">
        {t('skipToContent')}
      </a>
      <div className="announcement-bar"><span aria-hidden="true">✦</span>{t('homeNote')}<span aria-hidden="true">✦</span></div>
      <header className="site-header">
        <Link className="wordmark" to="/" aria-label="LDYN" onClick={() => setMenuOpen(false)}>
          <span className="wordmark-mark" aria-hidden="true">◇</span>LDYN<span className="wordmark-dot" aria-hidden="true">.</span>
        </Link>
        <button className="menu-toggle" type="button" aria-expanded={menuOpen} aria-controls="primary-navigation"
          onClick={() => setMenuOpen((open) => !open)}><span className="visually-hidden">{t('menuToggle')}</span><span aria-hidden="true">{menuOpen ? '×' : '☰'}</span></button>
        <div className={`header-controls${menuOpen ? ' is-open' : ''}`}>
          <nav id="primary-navigation" aria-label={t('navigationLabel')}>
            <NavLink className="nav-link" to="/" end onClick={() => setMenuOpen(false)}>{t('homeLink')}</NavLink>
            <NavLink className="nav-link" to="/products" onClick={() => setMenuOpen(false)}>{t('catalogTitle')}</NavLink>
            <NavLink className="nav-link nav-link-utility" to="/wishlist" onClick={() => setMenuOpen(false)}>{t('wishlistTitle')}</NavLink>
            <NavLink className="nav-link nav-link-utility" to="/compare" onClick={() => setMenuOpen(false)}>{t('compareTitle')}</NavLink>
            <NavLink className="nav-link nav-link-utility" to="/cart" onClick={() => setMenuOpen(false)}>{t('cartTitle')}</NavLink>
          </nav>
        </div>
        <LanguageSelector />
        <div className="mobile-quick-links" aria-label={t('mobileQuickLinks')}>
          <Link to="/wishlist" aria-label={t('wishlistTitle')}>♡</Link>
          <Link to="/compare" aria-label={t('compareTitle')}>◇</Link>
          <Link to="/cart" aria-label={t('cartTitle')}>▢</Link>
        </div>
      </header>
      <main id="main-content" className="main-content" tabIndex={-1}>
        <Outlet />
      </main>
      <footer className="site-footer">
        <div><span className="footer-brand">LDYN</span><p>{t('siteDescription')}</p></div>
        <div className="footer-note"><span aria-hidden="true">✦</span><span>{t('openingNote')}</span><span aria-hidden="true">✦</span></div>
      </footer>
    </div>
  )
}
