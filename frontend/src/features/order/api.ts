export type OrderStatus = 'PENDING_PAYMENT' | 'CONFIRMED' | 'PREPARING' | 'READY_TO_SHIP' | 'COMPLETED' | 'CANCELLED'

export interface OrderListItem {
  id: string
  orderNumber: string
  customerId: string
  customerEmail: string
  status: OrderStatus
  total: { amount: number; currency: 'VND' }
  createdAt: string
  itemCount: number
}

export interface OrderItem {
  id: string
  productId: string
  quantity: number
  sku: string
  name: string
  slug: string
  unitPrice: { amount: number; currency: 'VND' }
  lineTotal: { amount: number; currency: 'VND' }
}

export interface OrderDetail extends OrderListItem {
  checkoutId: string
  paymentId: string
  paymentProvider: string
  paymentReference: string
  subtotal: { amount: number; currency: 'VND' }
  shippingFee: { amount: number; currency: 'VND' }
  updatedAt: string
  confirmedAt: string | null
  completedAt: string | null
  cancelledAt: string | null
  items: OrderItem[]
  address: { recipientName: string; phone: string; provinceName: string; wardName: string; addressLine: string; postalCode: string | null; label: string | null }
  statusHistory: { id: string; fromStatus: OrderStatus | null; toStatus: OrderStatus; actorType: string; reason: string | null; createdAt: string }[]
}

export type ShipmentStatus = 'NOT_CREATED' | 'CREATED' | 'WAITING_PICKUP' | 'PICKED_UP' | 'IN_TRANSIT' | 'OUT_FOR_DELIVERY' | 'DELIVERED' | 'DELIVERY_FAILED' | 'RETURNING' | 'RETURNED'

export interface Shipment {
  id: string
  orderId: string
  provider: string
  status: ShipmentStatus
  trackingNumber: string | null
  customerShippingFee: { amount: number; currency: 'VND' }
  updatedAt: string
  deliveredAt: string | null
}

export class OrderRequestError extends Error {
  readonly status: number
  readonly code: string | undefined
  constructor(status: number, code?: string) { super('Order request failed'); this.status = status; this.code = code }
}

async function request(path: string, signal?: AbortSignal): Promise<unknown> {
  const init: RequestInit = { credentials: 'include', cache: 'no-store' }
  if (signal) init.signal = signal
  const result = await fetch(path, init)
  if (!result.ok) {
    let code: string | undefined
    try { const body = await result.json() as { code?: unknown }; if (typeof body.code === 'string') code = body.code } catch { /* status is enough */ }
    throw new OrderRequestError(result.status, code)
  }
  return result.json()
}

function isMoney(value: unknown): value is { amount: number; currency: 'VND' } {
  return typeof value === 'object' && value !== null && (value as { currency?: unknown }).currency === 'VND'
    && Number.isSafeInteger((value as { amount?: unknown }).amount) && ((value as { amount: number }).amount >= 0)
}

function parseList(value: unknown): OrderListItem[] {
  if (!Array.isArray(value)) throw new OrderRequestError(502)
  return value as OrderListItem[]
}

function parseDetail(value: unknown): OrderDetail {
  if (typeof value !== 'object' || value === null || typeof (value as { id?: unknown }).id !== 'string'
    || !isMoney((value as { total?: unknown }).total) || !Array.isArray((value as { items?: unknown }).items)) throw new OrderRequestError(502)
  return value as OrderDetail
}

export async function loadOrders(signal?: AbortSignal): Promise<OrderListItem[]> { return parseList(await request('/api/v1/orders', signal)) }
export async function loadOrder(id: string): Promise<OrderDetail> { return parseDetail(await request(`/api/v1/orders/${encodeURIComponent(id)}`)) }
export async function loadShipment(id: string): Promise<Shipment> {
  const value = await request(`/api/v1/orders/${encodeURIComponent(id)}/shipment`)
  if (typeof value !== 'object' || value === null || typeof (value as { id?: unknown }).id !== 'string') throw new OrderRequestError(502)
  return value as Shipment
}
