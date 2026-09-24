import { useQuery } from '@tanstack/react-query'
import { Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { formatVnd } from '../features/catalog/formatPrice'
import { loadOrders } from '../features/order/api'
import { usePageTitle } from '../hooks/usePageTitle'

export function OrderHistoryPage() {
  const { t, i18n } = useTranslation()
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  usePageTitle(t('ordersDocumentTitle'))
  const orders = useQuery({ queryKey: ['orders'], queryFn: ({ signal }) => loadOrders(signal), retry: false })
  if (orders.isPending) return <section className="shopping-page"><p role="status">{t('shoppingLoading')}</p></section>
  if (orders.isError) return <section className="shopping-page"><h1>{t('ordersTitle')}</h1><p role="alert">{t('ordersLoadError')}</p></section>
  return <section className="shopping-page order-page" aria-labelledby="orders-title">
    <div className="shopping-heading"><div><p className="eyebrow">LDYN / ACCOUNT</p><h1 id="orders-title">{t('ordersTitle')}</h1></div><p>{t('ordersIntro')}</p></div>
    {orders.data.length === 0 ? <div className="order-empty"><h2>{t('ordersEmptyTitle')}</h2><p>{t('ordersEmptyCopy')}</p><Link className="button button-primary" to="/products">{t('catalogExplore')}</Link></div> : <ul className="order-list">
      {orders.data.map(order => <li className="order-list-card" key={order.id}><div><p className="eyebrow">{order.orderNumber}</p><h2>{t(`orderStatus_${order.status}`)}</h2><p>{new Date(order.createdAt).toLocaleDateString(locale === 'vi' ? 'vi-VN' : 'en-US')} · {order.itemCount} {t('ordersItems')}</p></div><div className="order-list-total"><strong>{formatVnd(order.total.amount, locale)}</strong><Link className="button button-secondary" to={`/orders/${order.id}`}>{t('ordersViewDetail')}</Link></div></li>)}
    </ul>}
  </section>
}
