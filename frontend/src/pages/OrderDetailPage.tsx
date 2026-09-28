import { useQuery } from '@tanstack/react-query'
import { Link, useParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { formatVnd } from '../features/catalog/formatPrice'
import { loadOrder, loadShipment } from '../features/order/api'
import { usePageTitle } from '../hooks/usePageTitle'

const statuses = ['CONFIRMED', 'PREPARING', 'READY_TO_SHIP', 'COMPLETED'] as const

export function OrderDetailPage() {
  const { t, i18n } = useTranslation(); const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'; const { orderId } = useParams(); usePageTitle(t('orderDetailDocumentTitle'))
  const order = useQuery({ queryKey: ['order', orderId], queryFn: () => loadOrder(orderId!), enabled: Boolean(orderId), retry: false })
  const shipment = useQuery({ queryKey: ['shipment', orderId], queryFn: () => loadShipment(orderId!), enabled: Boolean(orderId) && ['READY_TO_SHIP', 'COMPLETED'].includes(order.data?.status ?? ''), retry: false })
  if (order.isPending) return <section className="shopping-page"><p role="status">{t('shoppingLoading')}</p></section>
  if (order.isError || !order.data) return <section className="shopping-page"><h1>{t('orderDetailTitle')}</h1><p role="alert">{t('orderLoadError')}</p><Link className="button button-secondary" to="/orders">{t('ordersBack')}</Link></section>
  const data = order.data
  const currentIndex = statuses.indexOf(data.status as typeof statuses[number])
  return <section className="shopping-page order-page" aria-labelledby="order-detail-title">
    <div className="order-detail-top"><Link className="text-button" to="/orders">← {t('ordersBack')}</Link><Link className="text-button" to="/">← {t('homeLink')}</Link></div>
    <div className="shopping-heading"><div><p className="eyebrow">{data.orderNumber}</p><h1 id="order-detail-title">{t('orderDetailTitle')}</h1></div><p>{t('orderDetailIntro')}</p></div>
    <div className="order-meta"><span><small>{t('orderPlacedAt')}</small><strong>{new Date(data.createdAt).toLocaleString(locale === 'vi' ? 'vi-VN' : 'en-US')}</strong></span><span><small>{t('orderStatusLabel')}</small><strong>{t(`orderStatus_${data.status}`)}</strong></span></div>
    <div className="order-detail-layout"><main className="order-detail-main"><section className="order-panel"><div className="order-panel-heading"><div><p className="eyebrow">{t('orderSummaryLabel')}</p><h2>{t('orderItemsTitle')}</h2></div><span>{data.items.length} {t('ordersItems')}</span></div><ul className="order-item-list">{data.items.map(item => <li className="order-item" key={item.id}><span className="order-item-art" aria-hidden="true">◇</span><div><h3>{item.name}</h3><p>{item.sku}</p><small>{item.quantity} × {formatVnd(item.unitPrice.amount, locale)}</small></div><strong>{formatVnd(item.lineTotal.amount, locale)}</strong></li>)}</ul><div className="order-timeline"><p className="eyebrow">{t('orderTimelineTitle')}</p><ol>{statuses.map((status, index) => <li className={index <= currentIndex ? 'is-done' : ''} key={status}><span aria-hidden="true">{index < currentIndex ? '✓' : index + 1}</span><strong>{t(`orderStatus_${status}`)}</strong></li>)}</ol></div></section><section className="order-panel order-address"><p className="eyebrow">{t('checkoutAddressTitle')}</p><h2>{data.address.recipientName}</h2><p>{data.address.phone}<br />{data.address.addressLine}, {data.address.wardName}, {data.address.provinceName}</p></section>{shipment.data && <section className="order-panel order-shipment"><p className="eyebrow">{t('shipmentLabel')}</p><h2>{t(`shipmentStatus_${shipment.data.status}`)}</h2><p>{shipment.data.trackingNumber ? `${t('shipmentTracking')}: ${shipment.data.trackingNumber}` : t('shipmentPending')}</p></section>}</main><aside className="order-detail-sidebar"><section className="order-panel order-cost"><p className="eyebrow">{t('cartSummaryLabel')}</p><h2>{t('orderCostTitle')}</h2><dl><div><dt>{t('cartLineTotal')}</dt><dd>{formatVnd(data.subtotal.amount, locale)}</dd></div><div><dt>{t('checkoutShipping')}</dt><dd>{formatVnd(data.shippingFee.amount, locale)}</dd></div><div className="order-total"><dt>{t('cartTotal')}</dt><dd>{formatVnd(data.total.amount, locale)}</dd></div></dl></section><section className="order-support"><p className="eyebrow">{t('orderSupportLabel')}</p><h2>{t('orderSupportTitle')}</h2><p>{t('orderSupportCopy')}</p></section></aside></div>
  </section>
}
