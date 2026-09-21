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
  const cartMessage = cart.isError ? (cart.error instanceof ShoppingRequestError && cart.error.status === 401 ? t('shoppingSignInCart') : t('shoppingError')) : null
  const wishlistMessage = wishlist.isError ? (wishlist.error instanceof ShoppingRequestError && wishlist.error.status === 401 ? t('shoppingSignInWishlist') : t('shoppingError')) : null
  return <div className="shopping-actions">
    <button type="button" className="action-button action-primary" disabled={unavailable || cart.isPending} onClick={() => cart.mutate()}>
      {unavailable ? t('shoppingUnavailableAction') : cart.isSuccess ? t('cartAdded') : t('cartAdd')}
    </button>
    <button type="button" className="action-button action-secondary" disabled={wishlist.isPending} onClick={() => wishlist.mutate()}>
      {t('wishlistAdd')}
    </button>
    {cartMessage && <p className="action-helper" role="alert">{cartMessage}</p>}
    {wishlistMessage && <p className="action-helper" role="alert">{wishlistMessage}</p>}
  </div>
}
