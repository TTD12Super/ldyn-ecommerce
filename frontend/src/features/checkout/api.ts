export interface Address {
  id: string
  recipientName: string
  phone: string
  provinceCode: string
  provinceName: string
  wardCode: string
  wardName: string
  addressLine: string
  postalCode: string | null
  label: string | null
  isDefault: boolean
}
export interface CheckoutItem { productId: string; sku: string; name: string; slug: string; quantity: number; unitPrice: Money; lineTotal: Money }
export interface Money { amount: number; currency: 'VND' }
export interface Checkout { id: string; status: 'READY' | 'EXPIRED' | 'CANCELLED'; items: CheckoutItem[]; subtotal: Money; shippingFee: Money; total: Money; reservationExpiresAt: string; shippingAddress: Omit<Address, 'id' | 'isDefault'> }
export type PaymentStatus = 'PENDING' | 'PAID' | 'FAILED' | 'EXPIRED'
export interface Payment { id: string; checkoutId: string; status: PaymentStatus; amount: Money; currency: 'VND'; provider: string; providerReference: string | null; redirectUrl: string; expiresAt: string; paidAt: string | null }

export class CheckoutRequestError extends Error {
  readonly status: number
  readonly code: string | undefined
  constructor(status: number, code?: string) { super('Checkout request failed'); this.status = status; this.code = code }
}
function record(value: unknown): value is Record<string, unknown> { return typeof value === 'object' && value !== null }
function money(value: unknown): value is Money { return record(value) && value.currency === 'VND' && typeof value.amount === 'number' && Number.isSafeInteger(value.amount) && value.amount >= 0 }
async function response(path: string, init?: RequestInit): Promise<unknown> {
  const result = await fetch(path, { credentials: 'include', cache: 'no-store', ...init })
  if (!result.ok) { let code: string | undefined; try { const body = await result.json() as { code?: unknown }; if (typeof body.code === 'string') code = body.code } catch { /* sanitized status is enough */ } throw new CheckoutRequestError(result.status, code) }
  return result.status === 204 ? undefined : result.json()
}
async function csrf(): Promise<string> {
  const result = await fetch('/api/v1/auth/csrf', { credentials: 'include', cache: 'no-store' })
  if (!result.ok) throw new CheckoutRequestError(result.status)
  const body = await result.json() as { token?: unknown }
  if (typeof body.token !== 'string' || body.token.length < 16) throw new CheckoutRequestError(502)
  return body.token
}
async function mutate(path: string, method: string, body?: unknown, headers: Record<string, string> = {}): Promise<unknown> {
  const token = await csrf()
  const init: RequestInit = { method, headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': token, ...headers } }
  if (body !== undefined) init.body = JSON.stringify(body)
  return response(path, init)
}
function parseAddress(value: unknown): Address {
  if (!record(value) || typeof value.id !== 'string' || typeof value.recipientName !== 'string' || typeof value.phone !== 'string' || typeof value.provinceCode !== 'string' || typeof value.provinceName !== 'string' || typeof value.wardCode !== 'string' || typeof value.wardName !== 'string' || typeof value.addressLine !== 'string') throw new CheckoutRequestError(502)
  return value as unknown as Address
}
export async function loadAddresses(signal?: AbortSignal): Promise<Address[]> {
  const init: RequestInit = {}; if (signal) init.signal = signal
  const value = await response('/api/v1/addresses', init)
  if (!Array.isArray(value)) throw new CheckoutRequestError(502)
  return value.map(parseAddress)
}
export async function saveAddress(input: Omit<AddressRequest, 'isDefault'> & { isDefault: boolean }, id?: string): Promise<Address> {
  return parseAddress(await mutate(id ? `/api/v1/addresses/${encodeURIComponent(id)}` : '/api/v1/addresses', id ? 'PUT' : 'POST', input))
}
export async function deleteAddress(id: string): Promise<void> { await mutate(`/api/v1/addresses/${encodeURIComponent(id)}`, 'DELETE') as void }
export async function prepareCheckout(addressId: string, idempotencyKey: string, locale: 'vi' | 'en'): Promise<Checkout> {
  const value = await mutate(`/api/v1/checkout?locale=${locale}`, 'POST', { addressId }, { 'Idempotency-Key': idempotencyKey })
  if (!record(value) || typeof value.id !== 'string' || (value.status !== 'READY' && value.status !== 'EXPIRED' && value.status !== 'CANCELLED') || !money(value.subtotal) || !money(value.shippingFee) || !money(value.total) || !Array.isArray(value.items) || !record(value.shippingAddress)) throw new CheckoutRequestError(502)
  return value as unknown as Checkout
}
export async function loadCheckout(id: string): Promise<Checkout> {
  const value = await response(`/api/v1/checkout/${encodeURIComponent(id)}`)
  if (!record(value) || typeof value.id !== 'string' || !money(value.total)) throw new CheckoutRequestError(502)
  return value as unknown as Checkout
}
function parsePayment(value: unknown): Payment {
  if (!record(value) || typeof value.id !== 'string' || typeof value.checkoutId !== 'string' || !['PENDING', 'PAID', 'FAILED', 'EXPIRED'].includes(String(value.status)) || !money(value.amount) || typeof value.redirectUrl !== 'string') throw new CheckoutRequestError(502)
  return value as unknown as Payment
}
export async function createPayment(checkoutId: string, idempotencyKey: string): Promise<Payment> { return parsePayment(await mutate('/api/v1/payments', 'POST', { checkoutId }, { 'Idempotency-Key': idempotencyKey })) }
export async function loadPayment(id: string): Promise<Payment> { return parsePayment(await response(`/api/v1/payments/${encodeURIComponent(id)}`)) }
export interface AddressRequest { recipientName: string; phone: string; provinceCode: string; provinceName: string; wardCode: string; wardName: string; addressLine: string; postalCode?: string; label?: string; isDefault: boolean }
