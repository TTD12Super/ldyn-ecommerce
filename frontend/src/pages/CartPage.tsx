import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { formatVnd } from '../features/catalog/formatPrice'
import { clearCart, loadCart, removeCartItem, ShoppingRequestError, updateCartItem } from '../features/shopping/api'
import { usePageTitle } from '../hooks/usePageTitle'

export function CartPage() {
  const { t, i18n } = useTranslation(); const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'; usePageTitle(t('cartDocumentTitle'))
  const client = useQueryClient(); const cart = useQuery({ queryKey: ['cart', locale], queryFn: ({ signal }) => loadCart(locale, signal), retry: false })
  const refresh = () => client.invalidateQueries({ queryKey: ['cart', locale] })
  const update = useMutation({ mutationFn: ({ id, quantity }: { id: string; quantity: number }) => updateCartItem(id, quantity, locale), onSuccess: refresh })
  const remove = useMutation({ mutationFn: removeCartItem, onSuccess: refresh })
  const clear = useMutation({ mutationFn: clearCart, onSuccess: refresh })
  if (cart.isPending) return <section className="shopping-page"><p role="status">{t('shoppingLoading')}</p></section>
  if (cart.isError) return <section className="shopping-page"><h1>{t('cartTitle')}</h1><p role="alert">{cart.error instanceof ShoppingRequestError && cart.error.status === 401 ? t('shoppingSignIn') : t('shoppingError')}</p></section>
  return <section className="shopping-page" aria-labelledby="cart-title"><div className="breadcrumb"><span>{t('homeLink')}</span><span aria-hidden="true">/</span><span>{t('cartTitle')}</span></div><div className="shopping-heading"><div><p className="eyebrow"><span aria-hidden="true">✦</span> LDYN / 04</p><h1 id="cart-title">{t('cartTitle')}</h1></div><p>{t('cartAuthorityNote')}</p></div>
    {cart.data.items.length === 0 ? <div className="empty-state shopping-empty"><span className="empty-mark" aria-hidden="true">◇</span><p>{t('cartEmpty')}</p><Link className="button button-secondary" to="/products">{t('catalogExplore')}</Link></div> : <>
      <div className="shopping-layout"><ul className="shopping-list">{cart.data.items.map(item => <li key={item.productId} className="shopping-item">
        {item.primaryMedia?.kind === 'IMAGE' ? <img src={item.primaryMedia.url} alt={item.primaryMedia.alt_text ?? item.name ?? item.sku} loading="lazy" decoding="async" /> : <div className="shopping-item-art" aria-hidden="true">◇</div>}
        <div><div className="shopping-item-header"><p className="eyebrow">{item.sku}</p><span className={`availability availability-${item.availability.toLowerCase()}`}>{t(`availability_${item.availability}`)}</span></div><h2><Link to={`/products/${item.slug}`}>{item.name ?? item.sku}</Link></h2><p className="shopping-price">{formatVnd(item.price.amount, locale)}</p>
          {item.availability !== 'AVAILABLE' && <p className="shopping-warning" role="status">{t('shoppingUnavailable')}</p>}
          <label>{t('cartQuantity')}<input type="number" min="1" max="99" value={item.quantity} onChange={event => update.mutate({ id: item.productId, quantity: Number(event.currentTarget.value) })} /></label>
          <p className="shopping-line-total">{t('cartLineTotal')}: <strong>{formatVnd(item.lineTotal.amount, locale)}</strong></p><button className="text-button" type="button" onClick={() => remove.mutate(item.productId)}>{t('cartRemove')}</button>
        </div></li>)}</ul>
      <aside className="shopping-summary"><p className="eyebrow">{t('cartSummaryLabel')}</p><p>{t('cartTotal')}</p><strong>{formatVnd(cart.data.total.amount, locale)}</strong><small>{t('cartNoReservation')}</small><Link className="button button-primary" to="/checkout">{t('checkoutTitle')}</Link><button className="button button-secondary" type="button" onClick={() => clear.mutate()}>{t('cartClear')}</button></aside></div>
    </>}
  </section>
}
