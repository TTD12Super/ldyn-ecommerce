import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useState } from 'react'
import { Link } from 'react-router'
import { useTranslation } from 'react-i18next'
import { usePageTitle } from '../hooks/usePageTitle'
import { formatVnd } from '../features/catalog/formatPrice'
import { createProduct, loadAdminOrder, loadAdminOrders, loadAdminProducts, loadAdminShipment, loadAdminAudit, loadFinanceSummary, publishProduct, type AdminOrder, type AdminProduct } from '../features/admin/api'

type AdminIdentity = { id: string; email: string; roles: string[] }
class AdminAccessError extends Error { readonly status: number; constructor(status: number) { super('Admin access failed'); this.status = status } }

async function loadAdmin(signal: AbortSignal): Promise<AdminIdentity> {
  const response = await fetch('/api/v1/admin/me', { credentials: 'include', cache: 'no-store', signal })
  if (!response.ok) throw new AdminAccessError(response.status)
  const data = await response.json() as Record<string, unknown>
  if (typeof data.id !== 'string' || typeof data.email !== 'string' || !Array.isArray(data.roles) || !data.roles.includes('ADMIN')) throw new AdminAccessError(503)
  return { id: data.id, email: data.email, roles: data.roles as string[] }
}

const blank = { sku: '', slug: '', price: '', vi: '', en: '' }
function money(value: number) { return formatVnd(value, 'vi') }

export function AdminPage() {
  const { t } = useTranslation(); const client = useQueryClient(); usePageTitle(t('adminDocumentTitle'))
  const identity = useQuery({ queryKey: ['admin-identity'], queryFn: ({ signal }) => loadAdmin(signal), retry: false, gcTime: 0 })
  const products = useQuery({ queryKey: ['admin-products'], queryFn: ({ signal }) => loadAdminProducts(signal), enabled: identity.isSuccess })
  const orders = useQuery({ queryKey: ['admin-orders'], queryFn: ({ signal }) => loadAdminOrders(signal), enabled: identity.isSuccess })
  const finance = useQuery({ queryKey: ['finance-summary'], queryFn: ({ signal }) => loadFinanceSummary(signal), enabled: identity.isSuccess })
  const audit = useQuery({ queryKey: ['admin-audit'], queryFn: ({ signal }) => loadAdminAudit(signal), enabled: identity.isSuccess })
  const [form, setForm] = useState(blank); const [notice, setNotice] = useState(''); const [selectedOrder, setSelectedOrder] = useState<string>()
  const draft = useMutation({ mutationFn: () => createProduct({ sku: form.sku.trim(), slug: form.slug.trim(), sellingPriceVnd: Number(form.price), translations: [{ locale: 'vi', name: form.vi.trim(), description: form.vi.trim() }, { locale: 'en', name: form.en.trim(), description: form.en.trim() }], categoryIds: [], collectionIds: [] }), onSuccess: () => { setForm(blank); setNotice(t('adminProductCreated')); void client.invalidateQueries({ queryKey: ['admin-products'] }) } })
  const publish = useMutation({ mutationFn: (id: string) => publishProduct(id), onSuccess: () => void client.invalidateQueries({ queryKey: ['admin-products'] }) })
  if (identity.isPending) return <p role="status">{t('adminLoading')}</p>
  if (identity.isError) { const status = identity.error instanceof AdminAccessError ? identity.error.status : 503; return <section aria-labelledby="admin-denied"><h1 id="admin-denied">{t(status === 401 ? 'adminSignInRequired' : status === 403 ? 'adminDenied' : 'adminUnavailable')}</h1><Link to="/">{t('backToHome')}</Link></section> }
  const items = products.data?.items ?? []; const orderItems = orders.data ?? []
  return <section className="admin-workspace" aria-labelledby="admin-title">
    <header className="admin-workspace__header"><div><p className="eyebrow">LDYN / ADMIN</p><h1 id="admin-title">LDYN Admin</h1><p>{t('adminSignedIn', { email: identity.data.email })}</p><p>{t('adminWorkspaceTitle')}</p></div><Link className="button button--secondary" to="/">{t('backToHome')}</Link></header>
    <div className="admin-workspace__grid">
      <section className="admin-panel" aria-labelledby="admin-products-title"><div className="admin-panel__heading"><h2 id="admin-products-title">{t('adminProducts')}</h2><span>{items.length}</span></div>
        <form className="admin-product-form" onSubmit={event => { event.preventDefault(); setNotice(''); draft.mutate() }}>
          <input required placeholder={t('adminProductSku')} value={form.sku} onChange={e => setForm({ ...form, sku: e.target.value })} />
          <input required placeholder={t('adminProductSlug')} pattern="[a-z0-9]+(?:-[a-z0-9]+)*" value={form.slug} onChange={e => setForm({ ...form, slug: e.target.value })} />
          <input required min="1" type="number" placeholder={t('adminProductPrice')} value={form.price} onChange={e => setForm({ ...form, price: e.target.value })} />
          <input required placeholder={t('adminProductNameVi')} value={form.vi} onChange={e => setForm({ ...form, vi: e.target.value })} />
          <input required placeholder={t('adminProductNameEn')} value={form.en} onChange={e => setForm({ ...form, en: e.target.value })} />
          <button className="button button--primary" disabled={draft.isPending}>{t('adminCreateDraft')}</button>
          {notice && <p role="status">{notice}</p>}{draft.isError && <p role="alert">{t('adminUnavailable')}</p>}
        </form>
        <div className="admin-list">{products.isPending && <p role="status">{t('adminLoading')}</p>}{!products.isPending && !items.length && <p>{t('adminNoItems')}</p>}{items.map((product: AdminProduct) => <article className="admin-list__row" key={product.id}><div><strong>{product.translations.find(value => value.locale === 'vi')?.name ?? product.slug}</strong><small>{product.sku} · {money(product.sellingPriceVnd)}</small></div><div><span className={`admin-status admin-status--${product.status.toLowerCase()}`}>{product.status === 'PUBLISHED' ? t('adminPublished') : t('adminDraft')}</span>{product.status === 'DRAFT' && <button className="button button--small" disabled={publish.isPending} onClick={() => publish.mutate(product.id)}>{t('adminPublish')}</button>}</div></article>)}</div>
      </section>
      <section className="admin-panel admin-panel--audit" aria-labelledby="admin-audit-title"><div className="admin-panel__heading"><h2 id="admin-audit-title">Audit log</h2><span>{audit.data?.length ?? 0}</span></div>{audit.isPending && <p role="status">{t('adminLoading')}</p>}{audit.data?.slice(0, 8).map(event => <div className="admin-audit-row" key={event.id}><strong>{event.action}</strong><span>{event.resourceType}{event.resourceId ? ` · ${event.resourceId.slice(0, 8)}` : ''}</span><time dateTime={event.occurredAt}>{new Date(event.occurredAt).toLocaleString()}</time></div>)}{audit.isError && <p role="alert">Audit log unavailable</p>}</section>
      <section className="admin-panel admin-panel--finance" aria-labelledby="admin-finance-title"><div className="admin-panel__heading"><h2 id="admin-finance-title">Finance</h2><span>VND</span></div>{finance.isPending && <p role="status">{t('adminLoading')}</p>}{finance.data && <div className="admin-finance-grid"><div><small>Revenue</small><strong>{money(finance.data.revenue)}</strong></div><div><small>Costs</small><strong>{money(finance.data.costs)}</strong></div><div><small>Net profit</small><strong>{money(finance.data.netProfit)}</strong></div><div><small>Margin</small><strong>{finance.data.margin.toFixed(2)}%</strong></div><div><small>Paid orders</small><strong>{finance.data.paidOrders}</strong></div><div><small>Average order</small><strong>{money(finance.data.averageOrderValue)}</strong></div></div>}{finance.isError && <p role="alert">Finance data unavailable</p>}</section>
      <section className="admin-panel" aria-labelledby="admin-orders-title"><div className="admin-panel__heading"><h2 id="admin-orders-title">{t('adminOrders')}</h2><span>{orderItems.length}</span></div><div className="admin-list">{orders.isPending && <p role="status">{t('adminLoading')}</p>}{!orders.isPending && !orderItems.length && <p>{t('adminNoItems')}</p>}{orderItems.map((order: AdminOrder) => <article className="admin-list__row" key={order.id}><button className="admin-list__link" onClick={() => setSelectedOrder(order.id)}><strong>{order.orderNumber}</strong><small>{order.customerEmail} · {money(order.total.amount)}</small></button><span className="admin-status">{order.status}</span></article>)}</div></section>
    </div>
    {selectedOrder && <AdminOrderPanel id={selectedOrder} onClose={() => setSelectedOrder(undefined)} />}
  </section>
}

function AdminOrderPanel({ id, onClose }: { id: string; onClose: () => void }) {
  const { t } = useTranslation(); const detail = useQuery({ queryKey: ['admin-order', id], queryFn: () => loadAdminOrder(id) }); const shipment = useQuery({ queryKey: ['admin-shipment', id], queryFn: () => loadAdminShipment(id), enabled: detail.isSuccess })
  if (detail.isPending) return <div className="admin-dialog"><p role="status">{t('adminLoading')}</p></div>
  if (detail.isError) return <div className="admin-dialog"><p role="alert">{t('adminUnavailable')}</p><button className="button button--secondary" onClick={onClose}>×</button></div>
  return <aside className="admin-dialog" aria-label={t('adminOrderDetail')}><button className="admin-dialog__close" onClick={onClose} aria-label="Close">×</button><p className="eyebrow">{detail.data.orderNumber}</p><h2>{t('adminOrderDetail')}</h2><p>{detail.data.customerEmail}</p><p><strong>{money(detail.data.total.amount)}</strong> · {detail.data.status}</p><h3>{t('adminShipment')}</h3><p>{shipment.data?.provider ?? '—'} · {shipment.data?.status ?? '—'}{shipment.data?.trackingNumber ? ` · ${shipment.data.trackingNumber}` : ''}</p><ul>{detail.data.items.map(item => <li key={item.name}>{item.name} × {item.quantity}</li>)}</ul></aside>
}
