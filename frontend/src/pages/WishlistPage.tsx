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
  return <section className="shopping-page" aria-labelledby="wishlist-title"><h1 id="wishlist-title">{t('wishlistTitle')}</h1>
    {wishlist.data.items.length === 0 ? <p>{t('wishlistEmpty')}</p> : <ul className="shopping-list">{wishlist.data.items.map(item => <li key={item.productId} className="shopping-item">
      {item.primaryMedia?.kind === 'IMAGE' && <img src={item.primaryMedia.url} alt={item.primaryMedia.alt_text ?? item.name ?? item.sku} />}
      <div><h2><Link to={`/products/${item.slug}`}>{item.name ?? item.sku}</Link></h2><p>{formatVnd(item.price.amount, locale)} · {t(`availability_${item.availability}`)}</p><button type="button" className="catalog-button" onClick={() => remove.mutate(item.productId)}>{t('wishlistRemove')}</button></div>
    </li>)}</ul>}
  </section>
}
