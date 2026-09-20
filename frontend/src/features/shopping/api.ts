import type { ProductMedia } from '../catalog/api'

export type Availability = 'AVAILABLE' | 'UNAVAILABLE' | 'UNPUBLISHED'

export interface ShoppingItem {
  productId: string
  sku: string
  slug: string
  name: string | null
  productStatus: 'PUBLISHED' | 'DRAFT' | 'ARCHIVED'
  price: { amount: number; currency: 'VND' }
  quantity: number
  lineTotal: { amount: number; currency: 'VND' }
  availability: Availability
  primaryMedia?: ProductMedia | null
}

export interface Cart { items: ShoppingItem[]; total: { amount: number; currency: 'VND' } }
export interface Wishlist { items: ShoppingItem[] }

export class ShoppingRequestError extends Error {
  readonly status: number
  readonly code: string | undefined
  constructor(status: number, code?: string) { super('Shopping request failed'); this.status = status; this.code = code }
}

function isRecord(value: unknown): value is Record<string, unknown> { return typeof value === 'object' && value !== null }
function isPrice(value: unknown): value is { amount: number; currency: 'VND' } {
  return isRecord(value) && value.currency === 'VND' && typeof value.amount === 'number' && Number.isSafeInteger(value.amount) && value.amount > 0
}
function isMoney(value: unknown): value is { amount: number; currency: 'VND' } {
  return isRecord(value) && value.currency === 'VND' && typeof value.amount === 'number' && Number.isSafeInteger(value.amount) && value.amount >= 0
}
function isMedia(value: unknown): value is ProductMedia {
  return isRecord(value) && typeof value.url === 'string' && /^\/api\/v1\/assets\/[0-9a-f-]+$/.test(value.url)
    && (value.kind === 'IMAGE' || value.kind === 'VIDEO')
}
function isItem(value: unknown): value is ShoppingItem {
  return isRecord(value) && typeof value.productId === 'string' && typeof value.sku === 'string' && typeof value.slug === 'string'
    && (value.name === null || typeof value.name === 'string')
    && (value.productStatus === 'PUBLISHED' || value.productStatus === 'DRAFT' || value.productStatus === 'ARCHIVED')
    && isPrice(value.price) && typeof value.quantity === 'number' && Number.isSafeInteger(value.quantity) && value.quantity >= 0
    && isMoney(value.lineTotal) && (value.availability === 'AVAILABLE' || value.availability === 'UNAVAILABLE' || value.availability === 'UNPUBLISHED')
    && (!('primaryMedia' in value) || value.primaryMedia === null || value.primaryMedia === undefined || isMedia(value.primaryMedia))
}
function parseItems(value: unknown): ShoppingItem[] {
  if (!isRecord(value) || !Array.isArray(value.items) || !value.items.every(isItem)) throw new ShoppingRequestError(502)
  return value.items
}
async function response(path: string, init?: RequestInit): Promise<unknown> {
  const result = await fetch(path, { credentials: 'include', cache: 'no-store', ...init })
  if (!result.ok) {
    let code: string | undefined
    try { const body = await result.json() as { code?: string }; code = body.code } catch { /* sanitized status is sufficient */ }
    throw new ShoppingRequestError(result.status, code)
  }
  if (result.status === 204) return undefined
  return result.json()
}
async function csrf(): Promise<string> {
  const result = await fetch('/api/v1/auth/csrf', { credentials: 'include', cache: 'no-store' })
  if (!result.ok) throw new ShoppingRequestError(result.status)
  const body = await result.json() as { token?: unknown }
  if (typeof body.token !== 'string' || body.token.length < 16) throw new ShoppingRequestError(502)
  return body.token
}
async function mutate(path: string, method: string, body?: unknown): Promise<unknown> {
  const token = await csrf()
  const init: RequestInit = { method, headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': token } }
  if (body !== undefined) init.body = JSON.stringify(body)
  return response(path, init)
}

export async function loadCart(locale: 'vi' | 'en', signal?: AbortSignal): Promise<Cart> {
  const init: RequestInit = {}; if (signal) init.signal = signal
  const value = await response(`/api/v1/cart?locale=${locale}`, init)
  if (!isRecord(value) || !Array.isArray(value.items) || !value.items.every(isItem) || !isPrice(value.total)) throw new ShoppingRequestError(502)
  return value as unknown as Cart
}
export async function addCartItem(productId: string, quantity: number, locale: 'vi' | 'en'): Promise<Cart> {
  const value = await mutate(`/api/v1/cart/items?locale=${locale}`, 'POST', { productId, quantity })
  if (!isRecord(value) || !Array.isArray(value.items) || !value.items.every(isItem) || !isPrice(value.total)) throw new ShoppingRequestError(502)
  return value as unknown as Cart
}
export async function updateCartItem(productId: string, quantity: number, locale: 'vi' | 'en'): Promise<Cart> {
  const value = await mutate(`/api/v1/cart/items/${encodeURIComponent(productId)}?locale=${locale}`, 'PUT', { quantity })
  if (!isRecord(value) || !Array.isArray(value.items) || !value.items.every(isItem) || !isPrice(value.total)) throw new ShoppingRequestError(502)
  return value as unknown as Cart
}
export async function removeCartItem(productId: string): Promise<void> { await mutate(`/api/v1/cart/items/${encodeURIComponent(productId)}`, 'DELETE') as void }
export async function clearCart(): Promise<void> { await mutate('/api/v1/cart', 'DELETE') as void }
export async function loadWishlist(locale: 'vi' | 'en', signal?: AbortSignal): Promise<Wishlist> {
  const init: RequestInit = {}; if (signal) init.signal = signal
  const value = await response(`/api/v1/wishlist?locale=${locale}`, init); const items = parseItems(value); return { items }
}
export async function addWishlistItem(productId: string, locale: 'vi' | 'en'): Promise<Wishlist> {
  const items = parseItems(await mutate(`/api/v1/wishlist/items/${encodeURIComponent(productId)}?locale=${locale}`, 'PUT')); return { items }
}
export async function removeWishlistItem(productId: string): Promise<void> { await mutate(`/api/v1/wishlist/items/${encodeURIComponent(productId)}`, 'DELETE') as void }
