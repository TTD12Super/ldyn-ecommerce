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
  return <section className="shopping-page" aria-labelledby="cart-title"><h1 id="cart-title">{t('cartTitle')}</h1>
    {cart.data.items.length === 0 ? <p>{t('cartEmpty')}</p> : <>
      <ul className="shopping-list">{cart.data.items.map(item => <li key={item.productId} className="shopping-item">
        {item.primaryMedia?.kind === 'IMAGE' && <img src={item.primaryMedia.url} alt={item.primaryMedia.alt_text ?? item.name ?? item.sku} />}
        <div><h2><Link to={`/products/${item.slug}`}>{item.name ?? item.sku}</Link></h2><p>{formatVnd(item.price.amount, locale)} · {t(`availability_${item.availability}`)}</p>
          <label>{t('cartQuantity')}<input type="number" min="1" max="99" value={item.quantity} onChange={event => update.mutate({ id: item.productId, quantity: Number(event.currentTarget.value) })} /></label>
          <p>{t('cartLineTotal')}: {formatVnd(item.lineTotal.amount, locale)}</p><button className="catalog-button" type="button" onClick={() => remove.mutate(item.productId)}>{t('cartRemove')}</button>
        </div></li>)}</ul>
      <p className="shopping-total">{t('cartTotal')}: {formatVnd(cart.data.total.amount, locale)}</p><button className="catalog-button" type="button" onClick={() => clear.mutate()}>{t('cartClear')}</button>
    </>}
  </section>
}
