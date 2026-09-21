import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { formatVnd } from '../features/catalog/formatPrice'
import { loadWishlist, removeWishlistItem, ShoppingRequestError } from '../features/shopping/api'
import { usePageTitle } from '../hooks/usePageTitle'

export function WishlistPage() {
  const { t, i18n } = useTranslation(); const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'; usePageTitle(t('wishlistDocumentTitle'))
  const client = useQueryClient(); const wishlist = useQuery({ queryKey: ['wishlist', locale], queryFn: ({ signal }) => loadWishlist(locale, signal), retry: false })
  const remove = useMutation({ mutationFn: removeWishlistItem, onSuccess: () => client.invalidateQueries({ queryKey: ['wishlist', locale] }) })
  if (wishlist.isPending) return <section className="shopping-page"><p role="status">{t('shoppingLoading')}</p></section>
  if (wishlist.isError) return <section className="shopping-page"><h1>{t('wishlistTitle')}</h1><p role="alert">{wishlist.error instanceof ShoppingRequestError && wishlist.error.status === 401 ? t('shoppingSignIn') : t('shoppingError')}</p></section>
  return <section className="shopping-page" aria-labelledby="wishlist-title"><div className="breadcrumb"><span>{t('homeLink')}</span><span aria-hidden="true">/</span><span>{t('wishlistTitle')}</span></div><div className="shopping-heading"><div><p className="eyebrow"><span aria-hidden="true">✦</span> LDYN / 05</p><h1 id="wishlist-title">{t('wishlistTitle')}</h1></div><p>{t('wishlistNote')}</p></div>
    {wishlist.data.items.length === 0 ? <div className="empty-state shopping-empty"><span className="empty-mark" aria-hidden="true">♡</span><p>{t('wishlistEmpty')}</p><Link className="button button-secondary" to="/products">{t('catalogExplore')}</Link></div> : <ul className="shopping-list wishlist-list">{wishlist.data.items.map(item => <li key={item.productId} className="shopping-item">
      <Link className="shopping-item-link" to={`/products/${item.slug}`} aria-label={item.name ?? item.sku}>{item.primaryMedia?.kind === 'IMAGE' ? <img src={item.primaryMedia.url} alt={item.primaryMedia.alt_text ?? item.name ?? item.sku} loading="lazy" decoding="async" /> : <div className="shopping-item-art" aria-hidden="true">♡</div>}</Link>
      <div><div className="shopping-item-header"><p className="eyebrow">{item.sku}</p><span className={`availability availability-${item.availability.toLowerCase()}`}>{t(`availability_${item.availability}`)}</span></div><h2><Link to={`/products/${item.slug}`}>{item.name ?? item.sku}</Link></h2><p className="shopping-price">{formatVnd(item.price.amount, locale)}</p>{item.availability !== 'AVAILABLE' && <p className="shopping-warning" role="status">{t('shoppingUnavailable')}</p>}<button type="button" className="text-button" onClick={() => remove.mutate(item.productId)}>{t('wishlistRemove')}</button></div>
    </li>)}</ul>}
  </section>
}
