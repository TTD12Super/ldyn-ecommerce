import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { addCartItem, addWishlistItem, ShoppingRequestError } from './api'
import type { ProductSummary } from '../catalog/api'

export function ShoppingActions({ product }: { product: ProductSummary }) {
  const { t, i18n } = useTranslation()
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const client = useQueryClient()
  const cart = useMutation({ mutationFn: () => addCartItem(product.id, 1, locale), onSuccess: (value) => client.setQueryData(['cart', locale], value) })
  const wishlist = useMutation({ mutationFn: () => addWishlistItem(product.id, locale), onSuccess: (value) => client.setQueryData(['wishlist', locale], value) })
  const unavailable = product.availability !== undefined && product.availability !== 'AVAILABLE'
  const message = (error: unknown) => error instanceof ShoppingRequestError && error.status === 401 ? t('shoppingSignIn') : t('shoppingError')
  return <div className="shopping-actions">
    <button type="button" className="catalog-button" disabled={unavailable || cart.isPending} onClick={() => cart.mutate()}>
      {cart.isSuccess ? t('cartAdded') : t('cartAdd')}
    </button>
    <button type="button" className="catalog-button" disabled={wishlist.isPending} onClick={() => wishlist.mutate()}>
      {t('wishlistAdd')}
    </button>
    {(cart.isError || wishlist.isError) && <p role="alert">{message(cart.error ?? wishlist.error)}</p>}
    {unavailable && <p className="shopping-unavailable">{t('shoppingUnavailable')}</p>}
  </div>
}
