export type AdminProduct = {
  id: string; sku: string; slug: string; status: 'DRAFT' | 'PUBLISHED' | 'ARCHIVED'; sellingPriceVnd: number
  translations: { locale: 'vi' | 'en'; name: string; description: string }[]
}
export type AdminOrder = { id: string; orderNumber: string; customerEmail: string; status: string; total: { amount: number; currency: 'VND' }; createdAt: string; itemCount: number }
export type AdminOrderDetail = AdminOrder & { paymentReference: string; paymentProvider: string; items: { name: string; quantity: number; lineTotal: { amount: number; currency: 'VND' } }[] }

async function json<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(path, { credentials: 'include', cache: 'no-store', ...init })
  if (!response.ok) throw new Error(`ADMIN_${response.status}`)
  return (response.status === 204 ? undefined : await response.json()) as T
}
async function csrf() { return json<{ headerName: string; token: string }>('/api/v1/auth/csrf') }
async function mutate<T>(path: string, body?: unknown): Promise<T> {
  const token = await csrf()
  return json(path, { method: 'POST', headers: { 'Content-Type': 'application/json', [token.headerName]: token.token }, body: JSON.stringify(body ?? {}) })
}
export function loadAdminProducts(signal?: AbortSignal) { return json<{ items: AdminProduct[] }>('/api/v1/admin/products?page=0&size=100&sort=createdAt,desc', signal ? { signal } : undefined) }
export function loadAdminOrders(signal?: AbortSignal) { return json<AdminOrder[]>('/api/v1/admin/orders', signal ? { signal } : undefined) }
export function loadAdminOrder(id: string) { return json<AdminOrderDetail>(`/api/v1/admin/orders/${encodeURIComponent(id)}`) }
export function loadAdminShipment(id: string) { return json<{ status: string; trackingNumber: string | null; provider: string }>(`/api/v1/admin/orders/${encodeURIComponent(id)}/shipment`) }
export function createProduct(input: unknown) { return mutate<AdminProduct>('/api/v1/admin/products', input) }
export function publishProduct(id: string) { return mutate<AdminProduct>(`/api/v1/admin/products/${encodeURIComponent(id)}/publish`) }
export function transitionOrder(id: string, status: string) { return mutate<AdminOrderDetail>(`/api/v1/admin/orders/${encodeURIComponent(id)}/status`, { status }) }

export type FinanceSummary = { revenue: number; costs: number; grossProfit: number; netProfit: number; margin: number; paidOrders: number; averageOrderValue: number }
export function loadFinanceSummary(signal?: AbortSignal) { return json<FinanceSummary>('/api/v1/finance/summary', signal ? { signal } : undefined) }

export type AdminAuditEvent = { id: string; actorUserId: string | null; action: string; resourceType: string; resourceId: string | null; details: string; requestId: string; occurredAt: string }
export function loadAdminAudit(signal?: AbortSignal) { return json<AdminAuditEvent[]>('/api/v1/admin/audit-events?limit=50', signal ? { signal } : undefined) }
