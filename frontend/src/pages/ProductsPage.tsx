import { useEffect, useRef, useState, type ReactNode, type RefObject } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router'
import { loadProductFacets, loadProducts, type ProductFacetOption, type ProductFacets } from '../features/catalog/api'
import { formatVnd } from '../features/catalog/formatPrice'
import { usePageTitle } from '../hooks/usePageTitle'
import { usePageDescription } from '../hooks/usePageDescription'
import { ShoppingActions } from '../features/shopping/ShoppingActions'
import { CompareButton } from '../features/compare/CompareButton'
import { getProductFallbackImage } from '../features/catalog/productImage'
import { formatMoney, useDisplayCurrency } from '../features/catalog/currency'

type Translate = (key: string, options?: Record<string, unknown>) => string
type FilterToggle = (name: string, value: string) => void

const RANGE_FILTERS = {
  innerDiameter: ['innerDiameterMinMm', 'innerDiameterMaxMm'],
  beadDiameter: ['beadDiameterMinMm', 'beadDiameterMaxMm'],
  price: ['minPriceVnd', 'maxPriceVnd'],
} as const

const DISCOVERY_FIELDS = ['gemstoneType', 'stoneGrade', 'stoneColor', 'stoneOrigin', 'stoneTreatment', 'productType'] as const
const PRODUCT_TYPE_GROUPS = [
  { labelKey: 'catalogProductGroupBracelets', values: ['BANGLE', 'BRACELET', 'BEAD_BRACELET', 'CUFF'] },
  { labelKey: 'catalogProductGroupRings', values: ['RING', 'HOLOLYTH_RING'] },
  { labelKey: 'catalogProductGroupNecklaces', values: ['NECKLACE', 'BEAD_NECKLACE', 'PENDANT', 'JADE_PLAQUE'] },
  { labelKey: 'catalogProductGroupEarrings', values: ['EARRINGS', 'STUD_EARRINGS', 'DROP_EARRINGS'] },
  { labelKey: 'catalogProductGroupOther', values: ['BROOCH', 'ANKLET', 'CHARM', 'JEWELRY_SET', 'LOOSE_STONE', 'CABOCHON', 'CARVING', 'ORNAMENT', 'OTHER'] },
] as const

export function ProductsPage() {
  const { t, i18n } = useTranslation()
  const translate: Translate = (key, options) => t(key as never, options as never) as unknown as string
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const currency = useDisplayCurrency()
  const [searchParams, setSearchParams] = useSearchParams()
  const [filtersOpen, setFiltersOpen] = useState(false)
  const requestedPage = Number(searchParams.get('page') ?? '0')
  const page = Number.isSafeInteger(requestedPage) && requestedPage >= 0 ? requestedPage : 0
  const requestKey = searchParams.toString()
  const query = searchParams.get('q') ?? ''
  const searchInputRef = useRef<HTMLInputElement>(null)
  const latestParamsRef = useRef(new URLSearchParams(searchParams))
  useEffect(() => { if (searchInputRef.current) searchInputRef.current.value = query }, [query])
  useEffect(() => { latestParamsRef.current = new URLSearchParams(searchParams) }, [searchParams])
  const selectedGemstones = searchParams.getAll('gemstoneType')
  const selectedGemstone = searchParams.get('gemstoneType')

  const products = useQuery({
    queryKey: ['catalog-products', locale, requestKey],
    queryFn: ({ signal }) => loadProducts(locale, searchParams, signal),
    retry: false, gcTime: 0, staleTime: 0, refetchOnMount: 'always',
  })
  const facets = useQuery({
    queryKey: ['catalog-facets', locale, selectedGemstone ?? 'all'],
    queryFn: ({ signal }) => loadProductFacets(locale, selectedGemstone, signal),
    retry: false, staleTime: 60_000,
  })
  usePageTitle(t('catalogDocumentTitle'))
  usePageDescription(t('catalogIntroduction'))

  function commitParams(next: URLSearchParams) {
    if (next.toString() === latestParamsRef.current.toString()) return
    latestParamsRef.current = next
    setSearchParams(next)
  }

  function update(name: string, value: string) {
    if ((latestParamsRef.current.get(name) ?? '') === value) return
    const next = new URLSearchParams(latestParamsRef.current)
    if (value) next.set(name, value); else next.delete(name)
    if (name !== 'page') next.delete('page')
    commitParams(next)
  }

  function commitSearch(value: string) { update('q', value.trim()) }

  function toggle(name: string, value: string) {
    const next = new URLSearchParams(latestParamsRef.current)
    const values = next.getAll(name)
    next.delete(name)
    if (values.includes(value)) values.splice(values.indexOf(value), 1)
    else values.push(value)
    values.forEach((entry) => next.append(name, entry))
    next.delete('page')
    commitParams(next)
  }

  function toggleProductType(_name: string, value: string) {
    const next = new URLSearchParams(latestParamsRef.current)
    const values = next.getAll('productType')
    next.delete('productType')
    if (values.includes(value)) values.splice(values.indexOf(value), 1)
    else values.push(value)
    values.forEach((entry) => next.append('productType', entry))
    const [targetMin, targetMax] = sizeRangeNames(values)
    const [sourceMin, sourceMax] = targetMin === 'innerDiameterMinMm'
      ? ['beadDiameterMinMm', 'beadDiameterMaxMm']
      : ['innerDiameterMinMm', 'innerDiameterMaxMm']
    if (!next.get(targetMin) && next.get(sourceMin)) next.set(targetMin, next.get(sourceMin)!)
    if (!next.get(targetMax) && next.get(sourceMax)) next.set(targetMax, next.get(sourceMax)!)
    next.delete(sourceMin)
    next.delete(sourceMax)
    next.delete('page')
    commitParams(next)
  }

  function selectGemstone(_name: string, value: string) {
    const next = new URLSearchParams(latestParamsRef.current)
    next.delete('gemstoneType')
    if (selectedGemstone !== value) next.append('gemstoneType', value)
    DISCOVERY_FIELDS.slice(1).forEach((field) => next.delete(field))
    next.delete('page')
    commitParams(next)
  }

  function removeFilter(name: string, value?: string) {
    const next = new URLSearchParams(latestParamsRef.current)
    if (name in RANGE_FILTERS) RANGE_FILTERS[name as keyof typeof RANGE_FILTERS].forEach((field) => next.delete(field))
    else if (value === undefined) next.delete(name)
    else {
      const remaining = next.getAll(name).filter((entry) => entry !== value)
      next.delete(name)
      remaining.forEach((entry) => next.append(name, entry))
    }
    next.delete('page')
    commitParams(next)
  }

  function clearFilters() {
    const next = new URLSearchParams()
    const query = latestParamsRef.current.get('q'); const sort = latestParamsRef.current.get('sort')
    if (query) next.set('q', query)
    if (sort) next.set('sort', sort)
    commitParams(next)
  }

  const facetData = facets.data
  const activeFilters = buildActiveFilters(searchParams, facetData, translate, locale)
  const activeCount = activeFilters.length
  const selectedProductTypes = searchParams.getAll('productType')
  const [sizeMinName, sizeMaxName] = sizeRangeNames(selectedProductTypes)

  return (
    <section className="catalog-page" aria-labelledby="catalog-title">
      {/* <div className="breadcrumb"><span>{t('homeLink')}</span><span aria-hidden="true">/</span><span>{t('catalogTitle')}</span></div> */}
      <header className="catalog-heading catalog-heading-wide">
        <div><p className="eyebrow"><span aria-hidden="true">✦</span> LDYN / 02</p><h1 id="catalog-title">{t('catalogTitle')}</h1></div>
        {/* <p>{t('catalogIntroduction')}</p> */}
      </header>

      <div className="discovery-bar discovery-toolbar">
        <label className="search-field"><span className="field-label">{t('catalogSearch')}</span><span className="search-input-wrap"><SearchIcon />
          <input ref={searchInputRef} type="search" maxLength={120} aria-label={t('catalogSearch')} placeholder={t('catalogSearchPlaceholder')} defaultValue={searchParams.get('q') ?? ''} onBlur={(event) => commitSearch(event.currentTarget.value)} onKeyDown={(event) => { if (event.key === 'Enter') commitSearch(event.currentTarget.value) }} />
        </span></label><div className="discovery-toolbar-actions"><button type="button" className={`filter-icon-button${filtersOpen ? ' is-active' : ''}`} aria-label={t('catalogFilters')} title={t('catalogFilters')} aria-expanded={filtersOpen} aria-controls="product-filters" onClick={() => setFiltersOpen((open) => !open)}><FilterIcon /><span className="visually-hidden">{t('catalogFilters')}</span></button>
          <label className="sort-field"><span className="field-label">{t('catalogSort')}</span><span className="sort-select-wrap"><select aria-label={t('catalogSort')} value={searchParams.get('sort') ?? 'createdAt,desc'} onChange={(event) => update('sort', event.currentTarget.value)}>
            <option value="createdAt,desc">{t('catalogSortNewest')}</option><option value="sellingPriceVnd,asc">{t('catalogSortPriceAsc')}</option><option value="sellingPriceVnd,desc">{t('catalogSortPriceDesc')}</option>
          </select><ChevronIcon /></span></label></div>
      </div>

      {filtersOpen && <section id="product-filters" className="filter-panel" aria-labelledby="filter-panel-title">
        <header className="filter-panel-header"><div><p className="eyebrow">LDYN / 02</p><h2 id="filter-panel-title"><span className="visually-hidden">{t('catalogFilters')}</span></h2><p className="filter-drawer-intro">{t('catalogFilterHint')}</p></div>
          {activeCount > 0 && <button type="button" className="text-button filter-clear-link" onClick={clearFilters}>{t('catalogClearFilters')}</button>}
        </header>
        <div className="filter-panel-content">
          {facets.isPending && <p className="filter-status" role="status">{t('catalogFacetsLoading')}</p>}
          {facets.isError && <p className="filter-status" role="status">{t('catalogFacetsError')}</p>}
          <FilterAccordion title={t('catalogFilterGemstone')} defaultOpen>
            <FacetOptions name="gemstoneType" options={facetData?.gemstones ?? []} params={searchParams} onToggle={selectGemstone} mode="radio" />
            {selectedGemstones.length > 1 && <p className="filter-helper">{t('catalogChooseOneGemstone')}</p>}
          </FilterAccordion>
          {selectedGemstone && facetData && <FilterAccordion title={facetData.gemstones.find((option) => option.value === selectedGemstone)?.label ?? selectedGemstone} defaultOpen>
            <GemstoneAttributeFilters key={selectedGemstone} facets={facetData} params={searchParams} onToggle={toggle} t={translate} selectedGemstone={selectedGemstone} />
          </FilterAccordion>}
          <FilterAccordion key={selectedGemstone ?? 'all'} title={t('catalogFilterProductType')} defaultOpen={!selectedGemstone}>
            <ProductTypeFilter options={facetData?.productTypes ?? []} params={searchParams} onToggle={toggleProductType} t={translate} />
          </FilterAccordion>
          <FilterAccordion title={t('catalogFilterSize')}>
            <p className="range-unit-label">mm</p>
            <RangeFields title={t('catalogFilterSize')} minName={sizeMinName} maxName={sizeMaxName} params={searchParams} update={update} t={translate} />
          </FilterAccordion>
          <FilterAccordion title={t('catalogFilterPrice')} className="price-filter-accordion">
            <RangeFields title={t('catalogFilterPrice')} minName="minPriceVnd" maxName="maxPriceVnd" params={searchParams} update={update} t={translate} price={true} locale={locale} />
          </FilterAccordion>
        </div>
      </section>}

      {activeFilters.length > 0 && <div className="active-filters"><div className="active-filters-heading"><p>{t('catalogActiveFilters')}</p><button type="button" className="text-button" onClick={clearFilters}>{t('catalogClearFilters')}</button></div>
        <ul>{activeFilters.map((filter) => <li key={filter.key}><button type="button" className="filter-chip" onClick={() => removeFilter(filter.name, filter.value)}><span>{filter.label}</span><XIcon /></button></li>)}</ul></div>}

      {products.isFetching || products.isPending ? <p role="status" className="catalog-feedback">{t('catalogLoading')}</p>
        : products.isError ? <div className="catalog-feedback"><p role="alert">{t('catalogError')}</p><button className="catalog-button" onClick={() => void products.refetch()}>{t('catalogRetry')}</button></div>
          : <><p className="result-count" aria-live="polite">{t('catalogResultCount', { count: products.data.totalElements })}</p>
            {products.data.items.length === 0 ? <div className="catalog-feedback empty-state"><h2>{t(activeCount > 0 ? 'catalogFilteredEmptyTitle' : page === 0 ? 'catalogEmptyTitle' : 'catalogEmptyPageTitle')}</h2><p>{t(activeCount > 0 ? 'catalogFilteredEmptyDescription' : page === 0 ? 'catalogEmptyDescription' : 'catalogEmptyPageDescription')}</p>{activeCount > 0 && <button type="button" className="catalog-button" onClick={clearFilters}>{t('catalogClearFilters')}</button>}</div>
              : <ul className="product-grid" aria-label={t('catalogTitle')}>{products.data.items.map((product) => <li key={product.id} className="product-card"><Link className="product-card-link" to={`/products/${product.slug}`} aria-label={product.name}>
                <div className="product-art">{product.primaryMedia?.kind === 'IMAGE' ? <img src={product.primaryMedia.url} alt={product.primaryMedia.alt_text ?? product.name} loading="lazy" sizes="(max-width: 480px) 50vw, (max-width: 900px) 33vw, 260px" decoding="async" /> : getProductFallbackImage(product) ? <img src={getProductFallbackImage(product)} alt={product.name} loading="lazy" sizes="(max-width: 480px) 50vw, (max-width: 900px) 33vw, 260px" decoding="async" /> : <div className="product-art-fallback"><span className="product-art-wordmark" aria-hidden="true">LDYN</span><span>{t('catalogNoMedia')}</span></div>}</div>
                <div className="product-card-body"><div className="product-card-meta"><p className="product-sku">{product.sku}</p>{product.availability && <span className={`availability availability-${product.availability.toLowerCase()}`}>{product.availability === 'UNAVAILABLE' ? t('availability_UNAVAILABLE_SHORT') : t(`availability_${product.availability}`)}</span>}</div><h2>{product.name}</h2><p className="product-price">{formatMoney(product.price.amount, locale, currency)}</p></div>
              </Link><div className="card-actions"><ShoppingActions product={product} /><CompareButton product={product} /></div></li>)}</ul>}
            {(products.data.totalPages > 1 || page > 0) && <nav className="catalog-pagination" aria-label={t('catalogPagination')}><button className="catalog-button" disabled={page === 0} onClick={() => update('page', String(page - 1))}>{t('catalogPrevious')}</button><p aria-live="polite">{t('catalogPageNumber', { page: page + 1 })}</p><button className="catalog-button" disabled={page + 1 >= products.data.totalPages} onClick={() => update('page', String(page + 1))}>{t('catalogNext')}</button></nav>}
          </>}
    </section>
  )
}

function FilterAccordion({ title, children, defaultOpen = false, className = '' }: { title: string; children: ReactNode; defaultOpen?: boolean; className?: string }) {
  const [open, setOpen] = useState(defaultOpen)
  return <details className={`filter-accordion${className ? ` ${className}` : ''}`} open={open} onToggle={(event) => setOpen(event.currentTarget.open)}><summary>{title}<ChevronIcon /></summary><div className="filter-accordion-body">{children}</div></details>
}

function GemstoneAttributeFilters({ facets, params, onToggle, t, selectedGemstone }: { facets: ProductFacets; params: URLSearchParams; onToggle: FilterToggle; t: Translate; selectedGemstone: string }) {
  const groups = [
    ['stoneGrade', selectedGemstone === 'JADEITE' ? t('catalogFilterGrade') : t('catalogFilterGradeGeneric'), facets.grades],
    ['stoneColor', t('catalogFilterColor'), facets.colors],
    ['stoneOrigin', t('catalogFilterOrigin'), facets.stoneOrigins],
    ['stoneTreatment', t('catalogFilterTreatment'), facets.stoneTreatments],
  ] as const
  return <div className="gemstone-attribute-groups">{groups.map(([name, label, options], index) => <FilterAccordion key={name} title={label} defaultOpen={index < 2}>
    <FacetOptions name={name} options={options} params={params} onToggle={onToggle} colorSwatches={name === 'stoneColor'} />
  </FilterAccordion>)}</div>
}

function ProductTypeFilter({ options, params, onToggle, t }: { options: ProductFacetOption[]; params: URLSearchParams; onToggle: FilterToggle; t: Translate }) {
  return <div className="product-type-groups">{PRODUCT_TYPE_GROUPS.map((group) => <FacetOptions key={group.labelKey} name="productType" label={t(group.labelKey)} options={options.filter((option) => (group.values as readonly string[]).includes(option.value))} params={params} onToggle={onToggle} />)}</div>
}

function sizeRangeNames(productTypes: string[]): [string, string] {
  return productTypes.length === 1 && productTypes[0] === 'BEAD_BRACELET'
    ? ['beadDiameterMinMm', 'beadDiameterMaxMm']
    : ['innerDiameterMinMm', 'innerDiameterMaxMm']
}

function FacetOptions({ name, label, options, params, onToggle, mode = 'checkbox', colorSwatches = false }: { name: string; label?: string; options: ProductFacetOption[]; params: URLSearchParams; onToggle: FilterToggle; mode?: 'checkbox' | 'radio'; colorSwatches?: boolean }) {
  if (options.length === 0) return <p className="filter-empty">—</p>
  return <fieldset className="facet-group">{label && <legend>{label}</legend>}<div className="facet-options">{options.map((option) => { const selected = mode === 'radio' ? params.get(name) === option.value : params.getAll(name).includes(option.value); return <label key={option.value} className={`facet-option${colorSwatches ? ' color-facet-option' : ''}${selected ? ' is-selected' : ''}`}>
    <input type={mode} name={mode === 'radio' ? name : undefined} checked={selected} onChange={() => onToggle(name, option.value)} />
    {colorSwatches && <span className={`color-swatch color-swatch-${option.value.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`} aria-hidden="true" />}
    <span>{option.label}</span>
  </label> })}</div></fieldset>
}

function RangeFields({ title, minName, maxName, params, update, t, price = false, locale = 'vi' }: { title: string; minName: string; maxName: string; params: URLSearchParams; update: (name: string, value: string) => void; t: Translate; price?: boolean; locale?: 'vi' | 'en' }) {
  const min = params.get(minName) ?? ''
  const max = params.get(maxName) ?? ''
  const minRef = useRef<HTMLInputElement>(null)
  const maxRef = useRef<HTMLInputElement>(null)
  useEffect(() => { if (minRef.current && document.activeElement !== minRef.current) minRef.current.value = displayRangeValue(min, price, locale) }, [min, price, locale])
  useEffect(() => { if (maxRef.current && document.activeElement !== maxRef.current) maxRef.current.value = displayRangeValue(max, price, locale) }, [max, price, locale])
  function commit(name: string, value: string) {
    const nextValue = price ? normalizePrice(value) : value.trim()
    if (nextValue !== (params.get(name) ?? '')) update(name, nextValue)
  }
  function adjust(name: string, current: string, direction: -1 | 1) {
    if (!current && direction < 0) return
    update(name, String(Math.max(0, (Number(normalizePrice(current)) || 0) + direction * 100000)))
  }
  return <fieldset className="range-fields" aria-label={title}><div className="range-fields-grid">
    <RangeInput title={title} label={t('catalogFrom')} name={minName} current={min} price={price} locale={locale} inputRef={minRef} t={t} onCommit={commit} onAdjust={adjust} />
    <RangeInput title={title} label={t('catalogTo')} name={maxName} current={max} price={price} locale={locale} inputRef={maxRef} t={t} onCommit={commit} onAdjust={adjust} />
  </div></fieldset>
}

function RangeInput({ title, label, name, current, price, locale, inputRef, t, onCommit, onAdjust }: { title: string; label: string; name: string; current: string; price: boolean; locale: 'vi' | 'en'; inputRef: RefObject<HTMLInputElement | null>; t: Translate; onCommit: (name: string, value: string) => void; onAdjust: (name: string, current: string, direction: -1 | 1) => void }) {
  const inputId = `catalog-range-${name}`
  return <div className="range-field"><label htmlFor={inputId}>{label}</label><div className={`range-input-control${price ? ' is-price' : ''}`}>
    {price && <button type="button" className="range-step-button" aria-label={priceButtonLabel(name, -1, t)} onClick={() => onAdjust(name, current, -1)}>−</button>}
    <input id={inputId} ref={inputRef} type={price ? 'text' : 'number'} inputMode={price ? 'numeric' : 'decimal'} min="0" step={price ? '100000' : '0.001'} aria-label={`${title} ${label}`} defaultValue={displayRangeValue(current, price, locale)} onChange={(event) => { if (price) event.currentTarget.value = displayRangeValue(event.currentTarget.value, true, locale) }} onBlur={(event) => onCommit(name, event.currentTarget.value)} onKeyDown={(event) => { if (event.key === 'Enter') onCommit(name, event.currentTarget.value) }} />
    {price && <button type="button" className="range-step-button" aria-label={priceButtonLabel(name, 1, t)} onClick={() => onAdjust(name, current, 1)}>+</button>}
  </div>{price && current && <small>{formatVnd(Number(current), locale)}</small>}</div>
}

function priceButtonLabel(name: string, direction: -1 | 1, t: Translate) {
  if (name === 'minPriceVnd') return t(direction < 0 ? 'catalogDecreaseMinPrice' : 'catalogIncreaseMinPrice')
  return t(direction < 0 ? 'catalogDecreaseMaxPrice' : 'catalogIncreaseMaxPrice')
}

function normalizePrice(value: string) { return value.replace(/\D/g, '') }
function displayRangeValue(value: string, price: boolean, locale: 'vi' | 'en') {
  if (!value) return ''
  if (!price) return value
  const digits = normalizePrice(value)
  return digits ? new Intl.NumberFormat(locale === 'vi' ? 'vi-VN' : 'en-US', { maximumFractionDigits: 0 }).format(Number(digits)) : ''
}

type ActiveFilter = { key: string; name: string; value?: string; label: string }

function buildActiveFilters(params: URLSearchParams, facets: ProductFacets | undefined, t: Translate, locale: 'vi' | 'en'): ActiveFilter[] {
  const result: ActiveFilter[] = []
  const excluded = new Set(['page', 'sort', 'q', ...Object.values(RANGE_FILTERS).flat()])
  for (const [name, value] of params.entries()) if (!excluded.has(name) && value) result.push({ key: `${name}-${value}`, name, value, label: `${filterName(name, t)}: ${facetLabel(name, value, facets)}` })
  for (const [name, fields] of Object.entries(RANGE_FILTERS)) {
    const min = params.get(fields[0]); const max = params.get(fields[1])
    if (min || max) {
      const unit = name === 'price' ? '' : ' mm'
      const format = (value: string) => name === 'price' ? formatVnd(Number(value), locale) : value
      result.push({ key: name, name, label: `${rangeLabel(name, t)}: ${min && max ? `${format(min)}–${format(max)}${unit}` : `${format(min ?? max ?? '')}${unit}`}` })
    }
  }
  return result
}

function facetLabel(name: string, value: string, facets?: ProductFacets) {
  const keys: Record<string, keyof ProductFacets> = { gemstoneType: 'gemstones', stoneGrade: 'grades', stoneColor: 'colors', stoneOrigin: 'stoneOrigins', stoneTreatment: 'stoneTreatments', productType: 'productTypes', species: 'species', primaryColor: 'primaryColors', treatment: 'treatments', origin: 'origins', jewelryType: 'jewelryTypes', transparency: 'transparencies', jadeTreatmentClassification: 'jadeClassifications', laboratory: 'laboratories', collection: 'collections', category: 'categories', availability: 'availability', hasCertificate: 'hasCertificate' }
  const option = keys[name] && facets?.[keys[name]]?.find((item) => item.value === value)
  return option?.label ?? value.replaceAll('_', ' ')
}

function filterName(name: string, t: Translate) {
  const labels: Record<string, string> = { gemstoneType: t('catalogFilterGemstone'), stoneGrade: t('catalogFilterGrade'), stoneColor: t('catalogFilterColor'), stoneOrigin: t('catalogFilterOrigin'), stoneTreatment: t('catalogFilterTreatment'), productType: t('catalogFilterProductType'), species: t('catalogLegacySpecies'), primaryColor: t('catalogLegacyColor'), transparency: t('catalogLegacyTransparency'), treatment: t('catalogLegacyTreatment'), origin: t('catalogLegacyOrigin'), jewelryType: t('catalogLegacyJewelry'), jadeTreatmentClassification: t('catalogLegacyTreatment'), laboratory: t('catalogLaboratory'), collection: t('catalogCollection'), category: t('catalogCategory'), availability: t('catalogAvailability'), hasCertificate: t('catalogCertificate') }
  return labels[name] ?? name
}

function rangeLabel(name: string, t: Translate) { return name === 'price' ? t('catalogFilterPrice') : t('catalogFilterSize') }

function SearchIcon() { return <svg className="ui-icon" viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="6.5" /><path d="m16 16 5 5" /></svg> }
function FilterIcon() { return <svg className="filter-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 5h16l-6.2 7.2v5.1l-3.6 1.7v-6.8L4 5Z" /></svg> }
function XIcon() { return <svg className="chip-remove-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="m7 7 10 10M17 7 7 17" /></svg> }
function ChevronIcon() { return <svg className="chevron-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="m6 9 6 6 6-6" /></svg> }
