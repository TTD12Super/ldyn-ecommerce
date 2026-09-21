import { useEffect, useRef, useState, type ReactNode } from 'react'
import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router'
import { loadProductFacets, loadProducts, type ProductFacetOption, type ProductFacets } from '../features/catalog/api'
import { formatVnd } from '../features/catalog/formatPrice'
import { usePageTitle } from '../hooks/usePageTitle'
import { usePageDescription } from '../hooks/usePageDescription'
import { ShoppingActions } from '../features/shopping/ShoppingActions'
import { CompareButton } from '../features/compare/CompareButton'

type Translate = (key: string, options?: Record<string, unknown>) => string
type FilterToggle = (name: string, value: string) => void

const RANGE_FILTERS = {
  innerDiameter: ['innerDiameterMinMm', 'innerDiameterMaxMm'],
  beadDiameter: ['beadDiameterMinMm', 'beadDiameterMaxMm'],
  price: ['minPriceVnd', 'maxPriceVnd'],
} as const

const DISCOVERY_FIELDS = ['gemstoneType', 'stoneGrade', 'stoneColor', 'stoneOrigin', 'stoneTreatment', 'productType'] as const

export function ProductsPage() {
  const { t, i18n } = useTranslation()
  const translate: Translate = (key, options) => t(key as never, options as never) as unknown as string
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const [searchParams, setSearchParams] = useSearchParams()
  const [filtersOpen, setFiltersOpen] = useState(false)
  const filterButtonRef = useRef<HTMLButtonElement>(null)
  const drawerRef = useRef<HTMLElement>(null)
  const closeButtonRef = useRef<HTMLButtonElement>(null)
  const requestedPage = Number(searchParams.get('page') ?? '0')
  const page = Number.isSafeInteger(requestedPage) && requestedPage >= 0 ? requestedPage : 0
  const requestKey = searchParams.toString()
  const selectedGemstones = searchParams.getAll('gemstoneType')
  const selectedGemstone = selectedGemstones.length === 1 ? selectedGemstones[0] ?? null : null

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

  useEffect(() => {
    if (!filtersOpen) return
    const previousOverflow = document.body.style.overflow
    document.body.style.overflow = 'hidden'
    closeButtonRef.current?.focus()
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setFiltersOpen(false)
        window.setTimeout(() => filterButtonRef.current?.focus(), 0)
        return
      }
      if (event.key !== 'Tab' || !drawerRef.current) return
      const focusable = [...drawerRef.current.querySelectorAll<HTMLElement>('button:not([disabled]), input:not([disabled]), select:not([disabled]), summary, [href]')]
      if (focusable.length === 0) return
      const first = focusable[0]
      const last = focusable[focusable.length - 1]
      if (!first || !last) return
      if (event.shiftKey && document.activeElement === first) { event.preventDefault(); last.focus() }
      else if (!event.shiftKey && document.activeElement === last) { event.preventDefault(); first.focus() }
    }
    document.addEventListener('keydown', onKeyDown)
    return () => { document.body.style.overflow = previousOverflow; document.removeEventListener('keydown', onKeyDown) }
  }, [filtersOpen])

  function closeFilters() {
    setFiltersOpen(false)
    window.setTimeout(() => filterButtonRef.current?.focus(), 0)
  }

  function update(name: string, value: string) {
    const next = new URLSearchParams(searchParams)
    if (value) next.set(name, value); else next.delete(name)
    if (name !== 'page') next.delete('page')
    setSearchParams(next)
  }

  function toggle(name: string, value: string) {
    const next = new URLSearchParams(searchParams)
    const values = next.getAll(name)
    next.delete(name)
    if (values.includes(value)) values.splice(values.indexOf(value), 1)
    else values.push(value)
    values.forEach((entry) => next.append(name, entry))
    next.delete('page')
    setSearchParams(next)
  }

  function selectGemstone(_name: string, value: string) {
    const next = new URLSearchParams(searchParams)
    next.delete('gemstoneType')
    if (selectedGemstone !== value) next.append('gemstoneType', value)
    DISCOVERY_FIELDS.slice(1).forEach((field) => next.delete(field))
    next.delete('page')
    setSearchParams(next)
  }

  function removeFilter(name: string, value?: string) {
    const next = new URLSearchParams(searchParams)
    if (name in RANGE_FILTERS) RANGE_FILTERS[name as keyof typeof RANGE_FILTERS].forEach((field) => next.delete(field))
    else if (value === undefined) next.delete(name)
    else {
      const remaining = next.getAll(name).filter((entry) => entry !== value)
      next.delete(name)
      remaining.forEach((entry) => next.append(name, entry))
    }
    next.delete('page')
    setSearchParams(next)
  }

  function clearFilters() {
    const next = new URLSearchParams()
    const query = searchParams.get('q'); const sort = searchParams.get('sort')
    if (query) next.set('q', query)
    if (sort) next.set('sort', sort)
    setSearchParams(next)
  }

  const facetData = facets.data
  const activeFilters = buildActiveFilters(searchParams, facetData, translate, locale)
  const activeCount = activeFilters.length
  const selectedProductTypes = searchParams.getAll('productType')
  const showInnerDiameter = selectedProductTypes.length === 0 || selectedProductTypes.includes('BANGLE')
  const showBeadDiameter = selectedProductTypes.length === 0 || selectedProductTypes.includes('BEAD_BRACELET')

  return (
    <section className="catalog-page" aria-labelledby="catalog-title">
      <div className="breadcrumb"><span>{t('homeLink')}</span><span aria-hidden="true">/</span><span>{t('catalogTitle')}</span></div>
      <header className="catalog-heading catalog-heading-wide">
        <div><p className="eyebrow"><span aria-hidden="true">✦</span> LDYN / 02</p><h1 id="catalog-title">{t('catalogTitle')}</h1></div>
        <p>{t('catalogIntroduction')}</p>
      </header>

      <div className="discovery-bar discovery-toolbar">
        <label className="search-field"><span className="field-label">{t('catalogSearch')}</span><span className="search-input-wrap"><SearchIcon />
          <input type="search" maxLength={120} aria-label={t('catalogSearch')} placeholder={t('catalogSearchPlaceholder')} value={searchParams.get('q') ?? ''} onChange={(event) => update('q', event.currentTarget.value)} />
        </span></label>
        <div className="catalog-toolbar-actions">
          <button ref={filterButtonRef} type="button" className="filter-trigger" aria-expanded={filtersOpen} aria-controls="product-filters" onClick={() => setFiltersOpen(true)}>
            <FilterIcon /><span>{t('catalogFilters')}</span>{activeCount > 0 && <span className="filter-count" aria-label={t('catalogActiveCount', { count: activeCount })}>{activeCount}</span>}
          </button>
          <label className="sort-field"><span className="field-label">{t('catalogSort')}</span><span className="sort-select-wrap"><select aria-label={t('catalogSort')} value={searchParams.get('sort') ?? 'createdAt,desc'} onChange={(event) => update('sort', event.currentTarget.value)}>
            <option value="createdAt,desc">{t('catalogSortNewest')}</option><option value="sellingPriceVnd,asc">{t('catalogSortPriceAsc')}</option><option value="sellingPriceVnd,desc">{t('catalogSortPriceDesc')}</option>
          </select><ChevronIcon /></span></label>
        </div>
      </div>

      {filtersOpen && <button type="button" className="filter-panel-backdrop" aria-label={t('catalogCloseFilters')} onClick={closeFilters} />}
      <aside ref={drawerRef} id="product-filters" className={`filter-drawer${filtersOpen ? ' is-open' : ''}`} hidden={!filtersOpen} role="dialog" aria-modal="true" aria-labelledby="filter-drawer-title">
        <header className="filter-panel-header"><div><p className="eyebrow">LDYN / 02</p><h2 id="filter-drawer-title">{t('catalogFilters')}</h2><p className="filter-drawer-intro">{t('catalogFilterHint')}</p></div>
          <button ref={closeButtonRef} type="button" className="filter-close-button" onClick={closeFilters} aria-label={t('catalogCloseFilters')}><CloseIcon /></button>
        </header>
        <div className="filter-drawer-content">
          {facets.isPending && <p className="filter-status" role="status">{t('catalogFacetsLoading')}</p>}
          {facets.isError && <p className="filter-status" role="alert">{t('catalogFacetsError')}</p>}
          <FilterAccordion title={t('catalogFilterGemstone')} defaultOpen>
            <FacetOptions name="gemstoneType" options={facetData?.gemstones ?? []} params={searchParams} onToggle={selectGemstone} mode="radio" />
            {selectedGemstones.length > 1 && <p className="filter-helper">{t('catalogChooseOneGemstone')}</p>}
          </FilterAccordion>
          {selectedGemstone && <FilterAccordion title={facetData?.gemstones?.find((option) => option.value === selectedGemstone)?.label ?? selectedGemstone} defaultOpen>
            <GemstoneAttributeFilters facets={facetData} params={searchParams} onToggle={toggle} t={translate} />
          </FilterAccordion>}
          <FilterAccordion title={t('catalogFilterProductType')} defaultOpen>
            <FacetOptions name="productType" options={facetData?.productTypes ?? []} params={searchParams} onToggle={toggle} />
          </FilterAccordion>
          <FilterAccordion title={t('catalogFilterSize')}>
            {showInnerDiameter && <RangeFields title={t('catalogInnerDiameter')} minName="innerDiameterMinMm" maxName="innerDiameterMaxMm" params={searchParams} update={update} t={translate} />}
            {showBeadDiameter && <RangeFields title={t('catalogBeadDiameter')} minName="beadDiameterMinMm" maxName="beadDiameterMaxMm" params={searchParams} update={update} t={translate} />}
            {!showInnerDiameter && !showBeadDiameter && <p className="filter-helper">{t('catalogSizeUnavailable')}</p>}
          </FilterAccordion>
          <FilterAccordion title={t('catalogFilterPrice')}>
            <RangeFields title={t('catalogFilterPrice')} minName="minPriceVnd" maxName="maxPriceVnd" params={searchParams} update={update} t={translate} price={true} locale={locale} />
          </FilterAccordion>
        </div>
        <footer className="filter-panel-actions"><button type="button" className="catalog-button catalog-button-quiet" onClick={clearFilters}>{t('catalogClearFilters')}</button>
          <button type="button" className="catalog-button catalog-button-primary" onClick={closeFilters}>{t('catalogShowResults', { count: products.data?.totalElements ?? 0 })}</button></footer>
      </aside>

      {activeFilters.length > 0 && <div className="active-filters"><div className="active-filters-heading"><p>{t('catalogActiveFilters')}</p><button type="button" className="text-button" onClick={clearFilters}>{t('catalogClearFilters')}</button></div>
        <ul>{activeFilters.map((filter) => <li key={filter.key}><button type="button" className="filter-chip" onClick={() => removeFilter(filter.name, filter.value)}><span>{filter.label}</span><XIcon /></button></li>)}</ul></div>}

      {products.isFetching || products.isPending ? <p role="status" className="catalog-feedback">{t('catalogLoading')}</p>
        : products.isError ? <div className="catalog-feedback"><p role="alert">{t('catalogError')}</p><button className="catalog-button" onClick={() => void products.refetch()}>{t('catalogRetry')}</button></div>
          : <><p className="result-count" aria-live="polite">{t('catalogResultCount', { count: products.data.totalElements })}</p>
            {products.data.items.length === 0 ? <div className="catalog-feedback empty-state"><h2>{t(page === 0 ? 'catalogEmptyTitle' : 'catalogEmptyPageTitle')}</h2><p>{t(page === 0 ? 'catalogEmptyDescription' : 'catalogEmptyPageDescription')}</p>{activeCount > 0 && <button type="button" className="catalog-button" onClick={clearFilters}>{t('catalogClearFilters')}</button>}</div>
              : <ul className="product-grid" aria-label={t('catalogTitle')}>{products.data.items.map((product) => <li key={product.id} className="product-card"><Link className="product-card-link" to={`/products/${product.slug}`} aria-label={product.name}>
                <div className="product-art">{product.primaryMedia?.kind === 'IMAGE' ? <img src={product.primaryMedia.url} alt={product.primaryMedia.alt_text ?? product.name} loading="lazy" sizes="(max-width: 480px) 50vw, (max-width: 900px) 33vw, 260px" decoding="async" /> : <div className="product-art-fallback"><span className="product-art-wordmark" aria-hidden="true">LDYN</span><span>{t('catalogNoMedia')}</span></div>}</div>
                <div className="product-card-body"><div className="product-card-meta"><p className="product-sku">{product.sku}</p>{product.availability && <span className={`availability availability-${product.availability.toLowerCase()}`}>{product.availability === 'UNAVAILABLE' ? t('availability_UNAVAILABLE_SHORT') : t(`availability_${product.availability}`)}</span>}</div><h2>{product.name}</h2><p className="product-price">{formatVnd(product.price.amount, locale)}</p></div>
              </Link><div className="card-actions"><ShoppingActions product={product} /><CompareButton product={product} /></div></li>)}</ul>}
            {(products.data.totalPages > 1 || page > 0) && <nav className="catalog-pagination" aria-label={t('catalogPagination')}><button className="catalog-button" disabled={page === 0} onClick={() => update('page', String(page - 1))}>{t('catalogPrevious')}</button><p aria-live="polite">{t('catalogPageNumber', { page: page + 1 })}</p><button className="catalog-button" disabled={page + 1 >= products.data.totalPages} onClick={() => update('page', String(page + 1))}>{t('catalogNext')}</button></nav>}
          </>}
    </section>
  )
}

function FilterAccordion({ title, children, defaultOpen = false }: { title: string; children: ReactNode; defaultOpen?: boolean }) {
  return <details className="filter-accordion" open={defaultOpen}><summary>{title}<ChevronIcon /></summary><div className="filter-accordion-body">{children}</div></details>
}

function GemstoneAttributeFilters({ facets, params, onToggle, t }: { facets: ProductFacets | undefined; params: URLSearchParams; onToggle: FilterToggle; t: Translate }) {
  const groups = [
    ['stoneGrade', t('catalogFilterGrade'), facets?.grades ?? []],
    ['stoneColor', t('catalogFilterColor'), facets?.colors ?? []],
    ['stoneOrigin', t('catalogFilterOrigin'), facets?.stoneOrigins ?? []],
    ['stoneTreatment', t('catalogFilterTreatment'), facets?.stoneTreatments ?? []],
  ] as const
  return <div className="gemstone-attribute-groups">{groups.map(([name, label, options]) => options.length > 0 && <FacetOptions key={name} name={name} label={label} options={options} params={params} onToggle={onToggle} colorSwatches={name === 'stoneColor'} />)}</div>
}

function FacetOptions({ name, label, options, params, onToggle, mode = 'checkbox', colorSwatches = false }: { name: string; label?: string; options: ProductFacetOption[]; params: URLSearchParams; onToggle: FilterToggle; mode?: 'checkbox' | 'radio'; colorSwatches?: boolean }) {
  if (options.length === 0) return <p className="filter-empty">—</p>
  return <fieldset className="facet-group">{label && <legend>{label}</legend>}<div className="facet-options">{options.map((option) => <label key={option.value} className={`facet-option${params.getAll(name).includes(option.value) ? ' is-selected' : ''}`}>
    <input type={mode} name={mode === 'radio' ? name : undefined} checked={params.getAll(name).includes(option.value)} onChange={() => onToggle(name, option.value)} />
    {colorSwatches && <span className={`color-swatch color-swatch-${option.value.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`} aria-hidden="true" />}
    <span>{option.label}</span><small>{option.count}</small>
  </label>)}</div></fieldset>
}

function RangeFields({ title, minName, maxName, params, update, t, price = false, locale = 'vi' }: { title: string; minName: string; maxName: string; params: URLSearchParams; update: (name: string, value: string) => void; t: Translate; price?: boolean; locale?: 'vi' | 'en' }) {
  return <fieldset className="range-fields"><legend>{title}</legend><div className="range-fields-grid"><label>{t('catalogFrom')}<input type="number" inputMode="decimal" min="0" step="1" aria-label={title + ' ' + t('catalogFrom')} value={params.get(minName) ?? ''} onChange={(event) => update(minName, event.currentTarget.value)} />{price && params.get(minName) && <small>{formatVnd(Number(params.get(minName)), locale)}</small>}</label><label>{t('catalogTo')}<input type="number" inputMode="decimal" min="0" step="1" aria-label={title + ' ' + t('catalogTo')} value={params.get(maxName) ?? ''} onChange={(event) => update(maxName, event.currentTarget.value)} />{price && params.get(maxName) && <small>{formatVnd(Number(params.get(maxName)), locale)}</small>}</label></div></fieldset>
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

function rangeLabel(name: string, t: Translate) { return name === 'price' ? t('catalogFilterPrice') : name === 'beadDiameter' ? t('catalogBeadDiameter') : t('catalogInnerDiameter') }

function SearchIcon() { return <svg className="ui-icon" viewBox="0 0 24 24" aria-hidden="true"><circle cx="11" cy="11" r="6.5" /><path d="m16 16 5 5" /></svg> }
function FilterIcon() { return <svg className="ui-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="M4 6h16M7 12h10M10 18h4" /></svg> }
function CloseIcon() { return <svg className="ui-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="m6 6 12 12M18 6 6 18" /></svg> }
function XIcon() { return <svg className="chip-remove-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="m7 7 10 10M17 7 7 17" /></svg> }
function ChevronIcon() { return <svg className="chevron-icon" viewBox="0 0 24 24" aria-hidden="true"><path d="m6 9 6 6 6-6" /></svg> }
