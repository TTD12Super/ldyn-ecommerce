import { isGemology, isJewelry, type Gemology, type Jewelry } from './gemology'

export type CatalogLocale = 'vi' | 'en'

export interface ProductSummary {
  id: string
  sku: string
  slug: string
  status: 'PUBLISHED'
  name: string
  price: { amount: number; currency: 'VND' }
  availability?: 'AVAILABLE' | 'UNAVAILABLE' | 'UNPUBLISHED'
  primaryMedia?: ProductMedia | null
}

export interface ProductMedia {
  id?: string
  url: string
  kind: 'IMAGE' | 'VIDEO'
  sort_order?: number
  is_primary?: boolean
  alt_text?: string | null
  content_type?: string
}

export interface ProductCertificate {
  id: string
  metadata?: { laboratory: string; reportNumber: string; issueDate: string | null; verificationUrl: string | null; verificationReference: string | null; reportedSnapshot: unknown; publiclyVisible: boolean }
}

export interface CatalogGroup {
  id: string
  slug: string
  name: string
  description: string
}

export interface ProductDetail extends ProductSummary {
  gemology?: Gemology | null
  jewelry?: Jewelry | null
  description: string
  seoTitle: string | null
  seoDescription: string | null
  categories: CatalogGroup[]
  collections: CatalogGroup[]
  media?: ProductMedia[]
  certificates?: ProductCertificate[]
}

export interface ProductPage {
  items: ProductSummary[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface ProductFacetOption {
  value: string
  label: string
  count: number
}

export interface ProductFacets {
  jewelryTypes: ProductFacetOption[]
  species: ProductFacetOption[]
  primaryColors: ProductFacetOption[]
  transparencies: ProductFacetOption[]
  treatments: ProductFacetOption[]
  jadeClassifications: ProductFacetOption[]
  origins: ProductFacetOption[]
  laboratories: ProductFacetOption[]
  collections: ProductFacetOption[]
  categories: ProductFacetOption[]
  availability: ProductFacetOption[]
  hasCertificate: ProductFacetOption[]
  gemstones?: ProductFacetOption[]
  grades?: ProductFacetOption[]
  colors?: ProductFacetOption[]
  stoneOrigins?: ProductFacetOption[]
  stoneTreatments?: ProductFacetOption[]
  productTypes?: ProductFacetOption[]
}

export class CatalogRequestError extends Error {
  readonly status: number

  constructor(status: number) {
    super('Catalog request failed')
    this.status = status
  }
}

function isRecord(value: unknown): value is Record<string, unknown> {
  return typeof value === 'object' && value !== null
}

function isProduct(value: unknown): value is ProductSummary {
  return isRecord(value) && typeof value.id === 'string' && typeof value.sku === 'string'
    && typeof value.slug === 'string' && /^[a-z0-9]+(?:-[a-z0-9]+)*$/.test(value.slug)
    && value.status === 'PUBLISHED' && typeof value.name === 'string'
    && isRecord(value.price) && value.price.currency === 'VND'
    && typeof value.price.amount === 'number' && Number.isSafeInteger(value.price.amount)
    && value.price.amount > 0
    && (!('availability' in value) || value.availability === 'AVAILABLE' || value.availability === 'UNAVAILABLE' || value.availability === 'UNPUBLISHED')
    && (!('primaryMedia' in value) || value.primaryMedia === null || value.primaryMedia === undefined || isMedia(value.primaryMedia))
}

function isMedia(value: unknown): value is ProductMedia {
  return isRecord(value) && typeof value.url === 'string' && /^\/api\/v1\/assets\/[0-9a-f-]+$/.test(value.url)
    && (value.kind === 'IMAGE' || value.kind === 'VIDEO')
}

function isGroup(value: unknown): value is CatalogGroup {
  return isRecord(value) && typeof value.id === 'string' && typeof value.slug === 'string'
    && typeof value.name === 'string' && typeof value.description === 'string'
}

function isOptionalText(value: unknown): value is string | null {
  return value === null || typeof value === 'string'
}

function isNonNegativeInteger(value: unknown): value is number {
  return typeof value === 'number' && Number.isSafeInteger(value) && value >= 0
}

function isFacetOption(value: unknown): value is ProductFacetOption {
  return isRecord(value) && typeof value.value === 'string' && value.value.length > 0
    && typeof value.label === 'string' && value.label.length > 0 && isNonNegativeInteger(value.count)
}

function isFacets(value: unknown): value is ProductFacets {
  const keys: (keyof ProductFacets)[] = ['jewelryTypes', 'species', 'primaryColors', 'transparencies', 'treatments',
    'jadeClassifications', 'origins', 'laboratories', 'collections', 'categories', 'availability', 'hasCertificate']
  const discoveryKeys: (keyof ProductFacets)[] = ['gemstones', 'grades', 'colors', 'stoneOrigins', 'stoneTreatments', 'productTypes']
  return isRecord(value) && keys.every((key) => Array.isArray(value[key]) && value[key].every(isFacetOption))
    && discoveryKeys.every((key) => !(key in value) || (Array.isArray(value[key]) && value[key].every(isFacetOption)))
}

async function request(path: string, signal: AbortSignal): Promise<unknown> {
  const response = await fetch(path, { credentials: 'include', cache: 'no-store', signal })
  if (!response.ok) throw new CatalogRequestError(response.status)
  return response.json()
}

export async function loadProducts(locale: CatalogLocale, search: URLSearchParams, signal: AbortSignal): Promise<ProductPage> {
  const params = new URLSearchParams(search)
  params.set('locale', locale)
  if (!params.has('page')) params.set('page', '0')
  if (!params.has('size')) params.set('size', '20')
  if (!params.has('sort')) params.set('sort', 'createdAt,desc')
  const data = await request(`/api/v1/products?${params}`, signal)
  if (!isRecord(data) || !Array.isArray(data.items) || !data.items.every(isProduct)
    || !isNonNegativeInteger(data.page) || !isNonNegativeInteger(data.size) || data.size < 1
    || !isNonNegativeInteger(data.totalElements) || !isNonNegativeInteger(data.totalPages)) {
    throw new CatalogRequestError(502)
  }
  return data as unknown as ProductPage
}

export async function loadProductFacets(locale: CatalogLocale, gemstoneType: string | null, signal: AbortSignal): Promise<ProductFacets> {
  const params = new URLSearchParams({ locale })
  if (gemstoneType) params.set('gemstoneType', gemstoneType)
  const data = await request(`/api/v1/products/facets?${params}`, signal)
  if (!isFacets(data)) throw new CatalogRequestError(502)
  return data
}

export async function loadProduct(slug: string, locale: CatalogLocale, signal: AbortSignal): Promise<ProductDetail> {
  const data = await request(`/api/v1/products/${encodeURIComponent(slug)}?locale=${locale}`, signal)
  if (!isProduct(data) || !('description' in data) || typeof data.description !== 'string'
    || !('seoTitle' in data) || !isOptionalText(data.seoTitle)
    || !('seoDescription' in data) || !isOptionalText(data.seoDescription)
    || !('categories' in data) || !Array.isArray(data.categories) || !data.categories.every(isGroup)
    || !('collections' in data) || !Array.isArray(data.collections) || !data.collections.every(isGroup)
    || ('media' in data && (!Array.isArray(data.media) || !data.media.every(isMedia)))
    || !isGemology('gemology' in data ? data.gemology : undefined)
    || !isJewelry('jewelry' in data ? data.jewelry : undefined)) {
    throw new CatalogRequestError(502)
  }
  return data as ProductDetail
}
