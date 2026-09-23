import { useQuery } from '@tanstack/react-query'
import { Link, useSearchParams } from 'react-router'
import { useTranslation } from 'react-i18next'
import { loadPayment } from '../features/checkout/api'
import { usePageTitle } from '../hooks/usePageTitle'
import { useRef } from 'react'

export function PaymentReturnPage() {
  const { t } = useTranslation(); usePageTitle(t('paymentDocumentTitle'))
  const [params] = useSearchParams(); const id = params.get('paymentId'); const attempts = useRef(0)
  const payment = useQuery({ queryKey: ['payment', id], queryFn: () => loadPayment(id!), enabled: Boolean(id), retry: false, refetchInterval: query => query.state.data?.status === 'PENDING' && attempts.current++ < 15 ? 1000 : false })
  const status = payment.data?.status
  const title = !id || payment.isError ? t('paymentError') : status === 'PAID' ? t('paymentPaid') : status === 'FAILED' ? t('paymentFailed') : status === 'EXPIRED' ? t('paymentExpired') : t('paymentPending')
  return <section className="shopping-page payment-status" aria-labelledby="payment-status-title"><p className="eyebrow">LDYN / PAYMENT</p><h1 id="payment-status-title">{title}</h1>{payment.isPending && <p role="status">{t('paymentChecking')}</p>}{status === 'PAID' && <p>{t('paymentPaidCopy')}</p>}{status === 'PENDING' && <p>{t('paymentPendingCopy')}</p>}{(status === 'FAILED' || status === 'EXPIRED' || payment.isError || !id) && <p>{t('paymentTryAgain')}</p>}<div className="button-row"><Link className="button button-primary" to="/products">{t('catalogExplore')}</Link><Link className="button button-secondary" to="/cart">{t('cartTitle')}</Link></div></section>
}
