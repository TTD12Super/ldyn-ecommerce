import { useState } from 'react'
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

export function ProductsPage() {
  const { t, i18n } = useTranslation()
  const translate: Translate = (key, options) => t(key as never, options as never) as unknown as string
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const [searchParams, setSearchParams] = useSearchParams()
  const [mobileFiltersOpen, setMobileFiltersOpen] = useState(false)
  const requestedPage = Number(searchParams.get('page') ?? '0')
  const page = Number.isSafeInteger(requestedPage) && requestedPage >= 0 ? requestedPage : 0
  const requestKey = searchParams.toString()
  const products = useQuery({
    queryKey: ['catalog-products', locale, requestKey],
    queryFn: ({ signal }) => loadProducts(locale, searchParams, signal),
    retry: false, gcTime: 0, staleTime: 0, refetchOnMount: 'always',
  })
  const facets = useQuery({
    queryKey: ['catalog-facets', locale],
    queryFn: ({ signal }) => loadProductFacets(locale, signal),
    retry: false, staleTime: 60_000,
  })
  usePageTitle(t('catalogDocumentTitle'))
  usePageDescription(t('catalogIntroduction'))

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
    if (values.includes(value)) values.splice(values.indexOf(value), 1); else values.push(value)
    values.forEach((entry) => next.append(name, entry))
    next.delete('page')
    setSearchParams(next)
  }

  function removeFilter(name: string, value: string) {
    const next = new URLSearchParams(searchParams)
    next.delete(name)
    let removed = false
    searchParams.getAll(name).forEach((entry) => { if (entry !== value || removed) next.append(name, entry); else removed = true })
    next.delete('page')
    setSearchParams(next)
  }

  function clearFilters() {
    setSearchParams(new URLSearchParams())
  }

  const filters = [...searchParams.entries()].filter(([name, value]) => name !== 'page' && name !== 'sort' && value)
  const facetData = facets.data
  const showJadeFilter = searchParams.getAll('species').includes('jadeite') || (facetData?.jadeClassifications.length ?? 0) > 0

  return (
    <section className="catalog-page" aria-labelledby="catalog-title">
      <div className="breadcrumb"><span>{t('homeLink')}</span><span aria-hidden="true">/</span><span>{t('catalogTitle')}</span></div>
      <header className="catalog-heading catalog-heading-wide">
        <div><p className="eyebrow"><span aria-hidden="true">✦</span> LDYN / 02</p><h1 id="catalog-title">{t('catalogTitle')}</h1></div>
        <p>{t('catalogIntroduction')}</p>
      </header>
      <div className="discovery-bar discovery-toolbar">
        <label className="search-field"><span className="field-label">{t('catalogSearch')}</span>
          <input type="search" maxLength={120} value={searchParams.get('q') ?? ''}
            onChange={(event) => update('q', event.currentTarget.value)} />
        </label>
        <label className="sort-field"><span className="field-label">{t('catalogSort')}</span>
          <select value={searchParams.get('sort') ?? 'createdAt,desc'} onChange={(event) => update('sort', event.currentTarget.value)}>
            <option value="createdAt,desc">{t('catalogSortNewest')}</option>
            <option value="sellingPriceVnd,asc">{t('catalogSortPriceAsc')}</option>
            <option value="sellingPriceVnd,desc">{t('catalogSortPriceDesc')}</option>
          </select>
        </label>
      </div>
      <button type="button" className="catalog-button mobile-filter-trigger" aria-expanded={mobileFiltersOpen}
        aria-controls="product-filters" onClick={() => setMobileFiltersOpen(true)}>
        {t('catalogMobileFilters')} <span>{filters.length > 0 ? `· ${filters.length}` : ''}</span>
      </button>
      {mobileFiltersOpen && <button type="button" className="filter-panel-backdrop" aria-label={t('catalogCloseFilters')}
        onClick={() => setMobileFiltersOpen(false)} />}
      <section id="product-filters" className={`filter-panel${mobileFiltersOpen ? ' is-open' : ''}`} aria-label={t('catalogFilters')}>
        <header className="filter-panel-header">
          <div><p className="eyebrow">LDYN / 02</p><h2>{t('catalogFilters')}</h2></div>
          <button type="button" className="filter-close-button" onClick={() => setMobileFiltersOpen(false)} aria-label={t('catalogCloseFilters')}>×</button>
        </header>
        {facets.isPending && <p className="filter-status" aria-live="polite">{t('catalogFacetsLoading')}</p>}
        {facets.isError && <p className="filter-status" aria-live="polite">{t('catalogFacetsError')}</p>}
        <div className="filter-section"><h3>{t('catalogFilterSectionGemstone')}</h3><div className="filter-groups">
          <FacetGroup label={t('catalogFilterGemology')} name="species" options={facetData?.species ?? []} params={searchParams} onToggle={toggle} t={translate} />
          <FacetGroup label={t('catalogFilterColor')} name="primaryColor" options={facetData?.primaryColors ?? []} params={searchParams} onToggle={toggle} t={translate} colorSwatches />
          <FacetGroup label={t('gem_transparency')} name="transparency" options={facetData?.transparencies ?? []} params={searchParams} onToggle={toggle} t={translate} />
          <FacetGroup label={t('gem_treatment')} name="treatment" options={facetData?.treatments ?? []} params={searchParams} onToggle={toggle} t={translate} />
          {showJadeFilter && <div><FacetGroup label={t('gem_jadeTreatmentClassification')} name="jadeTreatmentClassification" options={facetData?.jadeClassifications ?? []} params={searchParams} onToggle={toggle} t={translate} />{(facetData?.jadeClassifications.length ?? 0) > 0 && <p className="filter-helper">{t('catalogJadeHelper')}</p>}</div>}
        </div></div>
        <div className="filter-section"><h3>{t('catalogFilterSectionJewelry')}</h3><div className="filter-groups">
          <FacetGroup label={t('catalogFilterJewelry')} name="jewelryType" options={facetData?.jewelryTypes ?? []} params={searchParams} onToggle={toggle} t={translate} />
          <FacetGroup label={t('gem_origin')} name="origin" options={facetData?.origins ?? []} params={searchParams} onToggle={toggle} t={translate} />
        </div></div>
        <div className="filter-section"><h3>{t('catalogFilterSectionCertificate')}</h3><div className="filter-groups">
          <FacetGroup label={t('catalogCertificate')} name="hasCertificate" options={facetData?.hasCertificate ?? []} params={searchParams} onToggle={toggle} t={translate} />
          <FacetGroup label={t('catalogLaboratory')} name="laboratory" options={facetData?.laboratories ?? []} params={searchParams} onToggle={toggle} t={translate} />
        </div></div>
        <div className="filter-section"><h3>{t('catalogFilterSectionBrowse')}</h3><div className="filter-groups">
          <FacetGroup label={t('catalogCategory')} name="category" options={facetData?.categories ?? []} params={searchParams} onToggle={toggle} t={translate} />
          <FacetGroup label={t('catalogCollection')} name="collection" options={facetData?.collections ?? []} params={searchParams} onToggle={toggle} t={translate} />
          <FacetGroup label={t('catalogAvailability')} name="availability" options={facetData?.availability ?? []} params={searchParams} onToggle={toggle} t={translate} />
        </div></div>
        <fieldset className="numeric-filters"><legend>{t('catalogFilterMeasurements')}</legend><div className="numeric-filter-grid">
          <FilterInput label={t('catalogInnerDiameterMin')} name="innerDiameterMinMm" type="number" params={searchParams} update={update} />
          <FilterInput label={t('catalogInnerDiameterMax')} name="innerDiameterMaxMm" type="number" params={searchParams} update={update} />
          <FilterInput label={t('catalogBeadDiameterMin')} name="beadDiameterMinMm" type="number" params={searchParams} update={update} />
          <FilterInput label={t('catalogBeadDiameterMax')} name="beadDiameterMaxMm" type="number" params={searchParams} update={update} />
          <FilterInput label={t('catalogPriceMin')} name="minPriceVnd" type="number" step="1" params={searchParams} update={update} />
          <FilterInput label={t('catalogPriceMax')} name="maxPriceVnd" type="number" step="1" params={searchParams} update={update} />
        </div></fieldset>
        <footer className="filter-panel-actions">
          <button type="button" className="catalog-button catalog-button-quiet" onClick={clearFilters}>{t('catalogClearFilters')}</button>
          <button type="button" className="catalog-button catalog-button-primary" onClick={() => setMobileFiltersOpen(false)}>{t('catalogShowResults', { count: products.data?.totalElements ?? 0 })}</button>
        </footer>
      </section>
      {filters.length > 0 && <div className="active-filters">
        <div className="active-filters-heading"><p>{t('catalogActiveFilters')}</p><button type="button" className="text-button" onClick={clearFilters}>{t('catalogClearFilters')}</button></div>
        <ul>{filters.map(([name, value], index) => <li key={`${name}-${value}-${index}`}><button type="button" onClick={() => removeFilter(name, value)}>{filterName(name, translate)}: {activeValue(name, value, facetData, locale, translate)} <span aria-hidden="true">×</span></button></li>)}</ul>
      </div>}
      {products.isFetching || products.isPending ? <p role="status" className="catalog-feedback">{t('catalogLoading')}</p>
        : products.isError ? <div className="catalog-feedback">
          <p role="alert">{t('catalogError')}</p>
          <button className="catalog-button" onClick={() => void products.refetch()}>{t('catalogRetry')}</button>
        </div>
          : <>
            <p className="result-count" aria-live="polite">{t('catalogResultCount', { count: products.data.totalElements })}</p>
            {products.data.items.length === 0 ? <div className="catalog-feedback empty-state">
              <h2>{t(page === 0 ? 'catalogEmptyTitle' : 'catalogEmptyPageTitle')}</h2>
              <p>{t(page === 0 ? 'catalogEmptyDescription' : 'catalogEmptyPageDescription')}</p>
            </div> : <ul className="product-grid" aria-label={t('catalogTitle')}>
              {products.data.items.map((product) => <li key={product.id} className="product-card">
                <Link className="product-card-link" to={`/products/${product.slug}`} aria-label={product.name}>
                <div className="product-art">
                  {product.primaryMedia?.kind === 'IMAGE' ? <img src={product.primaryMedia.url} alt={product.primaryMedia.alt_text ?? product.name} loading="lazy" sizes="(max-width: 480px) 50vw, (max-width: 900px) 33vw, 260px" decoding="async" /> : <span aria-hidden="true">LDYN</span>}
                  <span className="product-art-index" aria-hidden="true">{product.primaryMedia?.kind === 'VIDEO' ? 'VIDEO' : 'LDYN'}</span>
                </div>
                <div className="product-card-body"><div className="product-card-meta"><p className="product-sku">{product.sku}</p>{product.availability && <span className={`availability availability-${product.availability.toLowerCase()}`}>{t(`availability_${product.availability}`)}</span>}</div>
                <h2>{product.name}</h2>
                <p className="product-price">{formatVnd(product.price.amount, locale)}</p>
                </div></Link><div className="card-actions"><ShoppingActions product={product} /><CompareButton product={product} /></div>
              </li>)}
            </ul>}
            {(products.data.totalPages > 1 || page > 0) && <nav className="catalog-pagination" aria-label={t('catalogPagination')}>
              <button className="catalog-button" disabled={page === 0} onClick={() => update('page', String(page - 1))}>{t('catalogPrevious')}</button>
              <p aria-live="polite">{t('catalogPageNumber', { page: page + 1 })}</p>
              <button className="catalog-button" disabled={page + 1 >= products.data.totalPages} onClick={() => update('page', String(page + 1))}>{t('catalogNext')}</button>
            </nav>}
          </>}
    </section>
  )
}

function FacetGroup({ label, name, options, params, onToggle, t, colorSwatches = false }: {
  label: string; name: string; options: ProductFacetOption[]; params: URLSearchParams; onToggle: (name: string, value: string) => void
  t: Translate; colorSwatches?: boolean
}) {
  if (options.length === 0) return null
  return <fieldset className="facet-group"><legend>{label}</legend><div className="facet-options">
    {options.map((option) => <label key={option.value} className="facet-option">
      <input type="checkbox" checked={params.getAll(name).includes(option.value)} onChange={() => onToggle(name, option.value)} />
      {colorSwatches && <span className={`color-swatch color-swatch-${option.value.toLowerCase().replace(/[^a-z0-9]+/g, '-')}`} aria-hidden="true" />}
      <span>{facetOptionLabel(name, option, t, options)}</span><small>{option.count}</small>
    </label>)}
  </div></fieldset>
}

function facetOptionLabel(name: string, option: ProductFacetOption, t: Translate, options: ProductFacetOption[]) {
  if (name === 'jewelryType' || name === 'transparency') return translationOrValue(t, `gem_${option.value}`, options, option.value)
  if (name === 'availability') return translationOrValue(t, `availability_${option.value}`, options, option.value)
  if (name === 'hasCertificate') return option.value === 'true' ? t('catalogCertificateYes') : t('catalogCertificateNo')
  return option.label
}

function facetLabel(name: string, value: string, facets: ProductFacets | undefined, t: Translate) {
  if (name === 'jewelryType') return translationOrValue(t, `gem_${value}`, facets?.jewelryTypes, value)
  if (name === 'transparency') return translationOrValue(t, `gem_${value}`, facets?.transparencies, value)
  if (name === 'availability') return translationOrValue(t, `availability_${value}`, facets?.availability, value)
  if (name === 'hasCertificate') return value === 'true' ? t('catalogCertificateYes') : t('catalogCertificateNo')
  const key = ({ species: 'species', primaryColor: 'primaryColors', treatment: 'treatments', jadeTreatmentClassification: 'jadeClassifications', origin: 'origins', laboratory: 'laboratories', collection: 'collections', category: 'categories' } as Record<string, keyof ProductFacets | undefined>)[name]
  return key && facets ? facets[key].find((option) => option.value === value)?.label ?? value.replaceAll('_', ' ') : value.replaceAll('_', ' ')
}

function activeValue(name: string, value: string, facets: ProductFacets | undefined, locale: 'vi' | 'en', t: Translate) {
  if (name === 'minPriceVnd') return `${t('catalogFrom')} ${formatVnd(Number(value), locale)}`
  if (name === 'maxPriceVnd') return `${t('catalogTo')} ${formatVnd(Number(value), locale)}`
  if (name.includes('DiameterMin')) return `${t('catalogFrom')} ${value} mm`
  if (name.includes('DiameterMax')) return `${t('catalogTo')} ${value} mm`
  return facetLabel(name, value, facets, t)
}

function translationOrValue(t: (key: string, options?: Record<string, unknown>) => string, key: string, options: ProductFacetOption[] | undefined, value: string) {
  const translated = t(key)
  return translated === key ? options?.find((option) => option.value === value)?.label ?? value : translated
}

function filterName(name: string, t: Translate) {
  const labels: Record<string, string> = { q: t('catalogSearch'), jewelryType: t('catalogFilterJewelry'), species: t('gem_species'), primaryColor: t('catalogFilterColor'), transparency: t('gem_transparency'), treatment: t('gem_treatment'), jadeTreatmentClassification: t('gem_jadeTreatmentClassification'), origin: t('gem_origin'), innerDiameterMinMm: t('catalogInnerDiameterMin'), innerDiameterMaxMm: t('catalogInnerDiameterMax'), beadDiameterMinMm: t('catalogBeadDiameterMin'), beadDiameterMaxMm: t('catalogBeadDiameterMax'), minPriceVnd: t('catalogPriceMin'), maxPriceVnd: t('catalogPriceMax'), hasCertificate: t('catalogCertificate'), laboratory: t('catalogLaboratory'), collection: t('catalogCollection'), category: t('catalogCategory'), availability: t('catalogAvailability') }
  return labels[name] ?? name
}

function FilterInput({ label, name, params, update, type = 'text', step = '0.001' }: {
  label: string; name: string; params: URLSearchParams; update: (name: string, value: string) => void; type?: string; step?: string
}) {
  return <label>{label}<input type={type} step={type === 'number' ? step : undefined} min={type === 'number' ? '0' : undefined} value={params.get(name) ?? ''} onChange={(event) => update(name, event.currentTarget.value)} /></label>
}
