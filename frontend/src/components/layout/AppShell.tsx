import { useEffect, useRef, useState, type ReactNode } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { Link, NavLink, Outlet, useLocation, useNavigate } from 'react-router'
import { useTranslation } from 'react-i18next'
import { LanguageSelector } from '../ui/LanguageSelector'
import { CurrencySelector } from '../ui/CurrencySelector'
import { formatVnd } from '../../features/catalog/formatPrice'
import { loadCart, removeCartItem, ShoppingRequestError, type Cart } from '../../features/shopping/api'
import { logout } from '../../features/auth/api'
import { track } from '../../features/behavior/tracker'
import { clearCustomerQueries, useCurrentUser } from '../../features/auth/session'

export function AppShell() {
  const { t, i18n } = useTranslation()
  const language = i18n.resolvedLanguage ?? 'vi'
  const locale = language === 'en' ? 'en' : 'vi'
  const [menuOpen, setMenuOpen] = useState(false)
  const [cartOpen, setCartOpen] = useState(false)
  const [accountOpen, setAccountOpen] = useState(false)
  const cartRef = useRef<HTMLDivElement>(null)
  const accountRef = useRef<HTMLDivElement>(null)
  const client = useQueryClient()
  const navigate = useNavigate()
  const location = useLocation()
  const current = useCurrentUser()
  const adminAccess = useQuery({
    queryKey: ['admin-identity'],
    queryFn: ({ signal }) => checkAdminAccess(signal),
    enabled: Boolean(current.data && (accountOpen || menuOpen)),
    retry: false,
    staleTime: 60_000,
  })
  const logoutMutation = useMutation({ mutationFn: logout, onSuccess: () => { clearCustomerQueries(client); setMenuOpen(false); setCartOpen(false); setAccountOpen(false); void navigate('/') } })
  const cart = useQuery({ queryKey: ['cart', locale], queryFn: ({ signal }) => loadCart(locale, signal), enabled: cartOpen, retry: false, staleTime: 30_000 })
  const remove = useMutation({ mutationFn: removeCartItem, onSuccess: () => client.invalidateQueries({ queryKey: ['cart', locale] }) })
  const cartCount = cart.data?.items.reduce((total, item) => total + item.quantity, 0) ?? 0
  useEffect(() => { track('PAGE_VIEW', { path: location.pathname }) }, [location.pathname])

  useEffect(() => {
    document.documentElement.lang = language
  }, [language])

  useEffect(() => {
    if (!cartOpen) return
    const close = (event: PointerEvent) => { if (!cartRef.current?.contains(event.target as Node)) setCartOpen(false) }
    const escape = (event: KeyboardEvent) => { if (event.key === 'Escape') setCartOpen(false) }
    document.addEventListener('pointerdown', close)
    document.addEventListener('keydown', escape)
    return () => { document.removeEventListener('pointerdown', close); document.removeEventListener('keydown', escape) }
  }, [cartOpen])

  useEffect(() => {
    if (!accountOpen) return
    const close = (event: PointerEvent) => { if (!accountRef.current?.contains(event.target as Node)) setAccountOpen(false) }
    const escape = (event: KeyboardEvent) => { if (event.key === 'Escape') setAccountOpen(false) }
    document.addEventListener('pointerdown', close)
    document.addEventListener('keydown', escape)
    return () => { document.removeEventListener('pointerdown', close); document.removeEventListener('keydown', escape) }
  }, [accountOpen])

  return (
    <div className="app-shell">
      <a className="skip-link" href="#main-content">
        {t('skipToContent')}
      </a>
      <div className="announcement-bar"><span aria-hidden="true">✦</span>{t('homeNote')}<span aria-hidden="true">✦</span></div>
      <header className="site-header">
        <Link className="wordmark" to="/" aria-label="LDYN" onClick={() => setMenuOpen(false)}>
          <img className="wordmark-logo" src="/images/ldyn-logo.jpg" alt="LDYN" decoding="async" />
        </Link>
        <button className="menu-toggle" type="button" aria-expanded={menuOpen} aria-controls="primary-navigation"
          onClick={() => setMenuOpen((open) => !open)}><span className="visually-hidden">{t('menuToggle')}</span>{menuOpen ? <CloseIcon /> : <MenuIcon />}</button>
        <div className={`header-controls${menuOpen ? ' is-open' : ''}`}>
          <nav id="primary-navigation" aria-label={t('navigationLabel')}>
            <NavLink className="nav-link" to="/" end onClick={() => setMenuOpen(false)}>{t('homeLink')}</NavLink>
            <NavLink className="nav-link" to="/products" onClick={() => setMenuOpen(false)}>{t('catalogTitle')}</NavLink>
            <NavLink className="nav-link" to="/knowledge" onClick={() => setMenuOpen(false)}>{language === 'en' ? 'Knowledge' : 'Kiến thức'}</NavLink>
            <NavLink className="nav-link nav-link-utility" to="/wishlist" onClick={() => setMenuOpen(false)}>{t('wishlistTitle')}</NavLink>
            <NavLink className="nav-link nav-link-utility" to="/compare" onClick={() => setMenuOpen(false)}>{t('compareTitle')}</NavLink>
          </nav>
          <div className="account-menu-wrap" ref={accountRef}>
            <button className="account-trigger" type="button" aria-expanded={accountOpen} aria-controls="account-menu" onClick={() => setAccountOpen(open => !open)}>
              <UserIcon /><span>{t('accountLabel')}</span><ChevronIcon open={accountOpen} />
            </button>
            {accountOpen && <div className="account-menu" id="account-menu" role="menu">
              {current.data ? <><span className="account-menu-email" role="presentation">{current.data.email}</span>{adminAccess.data && <Link className="account-menu-item" role="menuitem" to="/admin" onClick={() => setAccountOpen(false)}>{t('adminNav')}</Link>}<Link className="account-menu-item" role="menuitem" to="/orders" onClick={() => setAccountOpen(false)}>{t('accountOrders')}</Link><button className="account-menu-item" type="button" role="menuitem" onClick={() => logoutMutation.mutate()} disabled={logoutMutation.isPending}>{logoutMutation.isPending ? t('authSigningOut') : t('authLogout')}</button></>
                : <><Link className="account-menu-item" role="menuitem" to="/login" onClick={() => setAccountOpen(false)}>{t('authLoginAction')}</Link><Link className="account-menu-item" role="menuitem" to="/register" onClick={() => setAccountOpen(false)}>{t('authRegisterAction')}</Link><Link className="account-menu-item account-menu-muted" role="menuitem" to="/forgot-password" onClick={() => setAccountOpen(false)}>{t('authForgotPassword')}</Link></>}
            </div>}
          </div>
          <div className="mobile-account-links">
            {current.data ? <><span className="mobile-account-email">{current.data.email}</span>{adminAccess.data && <Link to="/admin" onClick={() => setMenuOpen(false)}>{t('adminNav')}</Link>}<Link to="/orders" onClick={() => setMenuOpen(false)}>{t('accountOrders')}</Link><button className="account-action" type="button" onClick={() => logoutMutation.mutate()} disabled={logoutMutation.isPending}>{logoutMutation.isPending ? t('authSigningOut') : t('authLogout')}</button></>
              : <><Link to="/login" onClick={() => setMenuOpen(false)}>{t('authLoginAction')}</Link><Link to="/register" onClick={() => setMenuOpen(false)}>{t('authRegisterAction')}</Link><Link to="/forgot-password" onClick={() => setMenuOpen(false)}>{t('authForgotPassword')}</Link></>}
          </div>
        </div>
        <LanguageSelector />
        <CurrencySelector />
        <div className="header-cart" ref={cartRef}>
          <Link className="cart-icon-button" to="/cart" aria-label={t('cartHeaderLabel', { count: cartCount })}
            aria-expanded={cartOpen} aria-haspopup="dialog" onClick={(event) => {
              if (!window.matchMedia('(max-width: 720px)').matches) { event.preventDefault(); setCartOpen((open) => !open) }
            }}>
            <CartIcon />{cartCount > 0 && <b aria-hidden="true">{cartCount > 99 ? '99+' : cartCount}</b>}
          </Link>
          {cartOpen && <MiniCart cart={cart.data} loading={cart.isPending} error={cart.error} locale={locale} onRemove={(id) => remove.mutate(id)} onClose={() => setCartOpen(false)} />}
        </div>
        <div className="mobile-quick-links" aria-label={t('mobileQuickLinks')}>
          <Link to="/wishlist" aria-label={t('wishlistTitle')}><HeartIcon /></Link>
          <Link to="/compare" aria-label={t('compareTitle')}><CompareIcon /></Link>
        </div>
      </header>
      <main id="main-content" className="main-content" tabIndex={-1}>
        <Outlet />
      </main>
      <footer className="site-footer">
        <div className="footer-grid">
          <div className="footer-intro"><span className="footer-brand">LDYN<span aria-hidden="true">.</span></span><p>{t('siteDescription')}</p><p className="footer-neutral-copy">{t('footerNeutralCopy')}</p></div>
          <div className="footer-column"><h2 id="footer-shop-title">{t('footerShopTitle')}</h2><Link to="/products">{t('catalogTitle')}</Link><Link to="/compare">{t('compareTitle')}</Link><Link to="/wishlist">{t('wishlistTitle')}</Link></div>
          <div className="footer-column"><h2 id="footer-information-title">{t('footerInformationTitle')}</h2><Link to="/products">{t('footerGemologyLink')}</Link><span>{t('footerCertificateNote')}</span></div>
          <div className="footer-column"><h2 id="footer-customer-title">{t('footerCustomerTitle')}</h2><Link to="/cart">{t('cartTitle')}</Link>{current.data ? <><Link to="/orders">{t('accountOrders')}</Link><span className="footer-account">{current.data.email}</span></> : <><Link to="/login">{t('authLoginAction')}</Link><Link to="/register">{t('authRegisterAction')}</Link></>}<Link to="/forgot-password">{t('authForgotPassword')}</Link></div>
        </div>
        <div className="footer-bottom"><span>© LDYN</span><span>{t('openingNote')}</span></div>
      </footer>
    </div>
  )
}

async function checkAdminAccess(signal: AbortSignal): Promise<boolean> {
  const response = await fetch('/api/v1/admin/me', { credentials: 'include', cache: 'no-store', signal })
  if (!response.ok) return false
  const data: unknown = await response.json()
  return typeof data === 'object' && data !== null && 'roles' in data
    && Array.isArray(data.roles) && data.roles.includes('ADMIN')
}

function Icon({ children }: { children: ReactNode }) {
  return <svg aria-hidden="true" className="header-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" strokeLinejoin="round">{children}</svg>
}
function CartIcon() { return <Icon><path d="M3 5h2l2.1 10.2a2 2 0 0 0 2 1.6h7.8a2 2 0 0 0 1.9-1.4L21 8H6" /><circle cx="10" cy="20" r="1" /><circle cx="18" cy="20" r="1" /></Icon> }
function HeartIcon() { return <Icon><path d="M20.8 8.8c0 5.2-8.8 10-8.8 10s-8.8-4.8-8.8-10A4.7 4.7 0 0 1 12 6.2a4.7 4.7 0 0 1 8.8 2.6Z" /></Icon> }
function CompareIcon() { return <Icon><path d="M7 4v13m0 0-3-3m3 3 3-3M17 20V7m0 0-3 3m3-3 3 3" /></Icon> }
function UserIcon() { return <Icon><circle cx="12" cy="8" r="3.2" /><path d="M5 20a7 7 0 0 1 14 0" /></Icon> }
function ChevronIcon({ open }: { open: boolean }) { return <svg aria-hidden="true" className={`account-chevron${open ? ' is-open' : ''}`} viewBox="0 0 16 16" fill="none" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" strokeLinejoin="round"><path d="m4 6 4 4 4-4" /></svg> }
function MenuIcon() { return <svg aria-hidden="true" className="menu-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round"><path d="M4 7h16M4 12h16M4 17h16" /></svg> }
function CloseIcon() { return <svg aria-hidden="true" className="menu-icon" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round"><path d="m6 6 12 12M18 6 6 18" /></svg> }

function MiniCart({ cart, loading, error, locale, onRemove, onClose }: {
  cart: Cart | undefined; loading: boolean; error: unknown; locale: 'vi' | 'en'; onRemove: (id: string) => void; onClose: () => void
}) {
  const { t } = useTranslation()
  return <aside className="mini-cart" role="dialog" aria-label={t('cartMiniTitle')}>
    <div className="mini-cart-heading"><h2>{t('cartMiniTitle')}</h2><button type="button" className="mini-cart-close" onClick={onClose} aria-label={t('cartMiniClose')}>×</button></div>
    {loading ? <p role="status" className="mini-cart-feedback">{t('shoppingLoading')}</p>
      : error || !cart ? <p className="mini-cart-feedback">{error instanceof ShoppingRequestError && error.status === 401 ? t('shoppingSignIn') : t('shoppingError')}</p>
        : cart.items.length === 0 ? <div className="mini-cart-empty"><span aria-hidden="true">◇</span><p>{t('cartMiniEmpty')}</p><Link className="button button-secondary" to="/products" onClick={onClose}>{t('catalogExplore')}</Link></div>
          : <><ul className="mini-cart-list">{cart.items.map(item => <li key={item.productId} className="mini-cart-item">
            {item.primaryMedia?.kind === 'IMAGE' ? <img src={item.primaryMedia.url} alt="" loading="lazy" decoding="async" /> : <span className="mini-cart-art" aria-hidden="true">◇</span>}
            <div><Link to={`/products/${item.slug}`} onClick={onClose}>{item.name ?? item.sku}</Link><small>{item.quantity} × {formatVnd(item.price.amount, locale)}</small></div>
            <button type="button" className="mini-cart-remove" onClick={() => onRemove(item.productId)} aria-label={`${t('cartRemove')}: ${item.name ?? item.sku}`}>×</button>
          </li>)}</ul><div className="mini-cart-total"><span>{t('cartTotal')}</span><strong>{formatVnd(cart.total.amount, locale)}</strong></div><Link className="button button-primary mini-cart-view" to="/cart" onClick={onClose}>{t('cartMiniView')}</Link></>}
  </aside>
}
