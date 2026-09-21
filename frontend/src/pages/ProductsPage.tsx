import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router'
import { loadProducts } from '../features/catalog/api'
import { formatVnd } from '../features/catalog/formatPrice'
import { usePageTitle } from '../hooks/usePageTitle'
import { usePageDescription } from '../hooks/usePageDescription'
import { ShoppingActions } from '../features/shopping/ShoppingActions'
import { CompareButton } from '../features/compare/CompareButton'

export function ProductsPage() {
  const { t, i18n } = useTranslation()
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const [searchParams, setSearchParams] = useSearchParams()
  const requestedPage = Number(searchParams.get('page') ?? '0')
  const page = Number.isSafeInteger(requestedPage) && requestedPage >= 0 ? requestedPage : 0
  const requestKey = searchParams.toString()
  const products = useQuery({
    queryKey: ['catalog-products', locale, requestKey],
    queryFn: ({ signal }) => loadProducts(locale, searchParams, signal),
    retry: false, gcTime: 0, staleTime: 0, refetchOnMount: 'always',
  })
  usePageTitle(t('catalogDocumentTitle'))
  usePageDescription(t('catalogIntroduction'))

  function update(name: string, value: string) {
    const next = new URLSearchParams(searchParams)
    if (value) next.set(name, value); else next.delete(name)
    if (name !== 'page') next.delete('page')
    setSearchParams(next)
  }

  const filters = [...searchParams.entries()].filter(([name, value]) => name !== 'page' && name !== 'sort' && value)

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
      <details className="discovery-filters">
        <summary><span>{t('catalogFilters')}</span><span className="filter-summary-hint">{filters.length > 0 ? `${filters.length} ${t('catalogActiveFilters').toLowerCase()}` : t('catalogFilterHint')}</span></summary>
        <div className="filter-grid">
          <FilterSelect label={t('gem_jewelryType')} value={searchParams.get('jewelryType') ?? ''} onChange={(value) => update('jewelryType', value)}
            options={[['BANGLE', t('gem_BANGLE')], ['BEAD_BRACELET', t('gem_BEAD_BRACELET')], ['RING', t('gem_RING')], ['NECKLACE', t('gem_NECKLACE')], ['OTHER', t('gem_OTHER')]]} />
          <FilterInput label={t('gem_species')} name="species" params={searchParams} update={update} />
          <FilterInput label={t('gem_primaryColor')} name="primaryColor" params={searchParams} update={update} />
          <FilterSelect label={t('gem_transparency')} value={searchParams.get('transparency') ?? ''} onChange={(value) => update('transparency', value)}
            options={[['TRANSPARENT', t('gem_TRANSPARENT')], ['TRANSLUCENT', t('gem_TRANSLUCENT')], ['OPAQUE', t('gem_OPAQUE')]]} />
          <FilterInput label={t('gem_treatment')} name="treatment" params={searchParams} update={update} />
          <FilterSelect label={t('gem_jadeTreatmentClassification')} value={searchParams.get('jadeTreatmentClassification') ?? ''} onChange={(value) => update('jadeTreatmentClassification', value)}
            options={['A', 'B', 'C', 'B+C'].map((value) => [value, value])} />
          <FilterInput label={t('gem_origin')} name="origin" params={searchParams} update={update} />
          <FilterInput label={t('catalogInnerDiameterMin')} name="innerDiameterMinMm" type="number" params={searchParams} update={update} />
          <FilterInput label={t('catalogInnerDiameterMax')} name="innerDiameterMaxMm" type="number" params={searchParams} update={update} />
          <FilterInput label={t('catalogBeadDiameterMin')} name="beadDiameterMinMm" type="number" params={searchParams} update={update} />
          <FilterInput label={t('catalogBeadDiameterMax')} name="beadDiameterMaxMm" type="number" params={searchParams} update={update} />
          <FilterInput label={t('catalogPriceMin')} name="minPriceVnd" type="number" step="1" params={searchParams} update={update} />
          <FilterInput label={t('catalogPriceMax')} name="maxPriceVnd" type="number" step="1" params={searchParams} update={update} />
          <FilterSelect label={t('catalogCertificate')} value={searchParams.get('hasCertificate') ?? ''} onChange={(value) => update('hasCertificate', value)}
            options={[["true", t('catalogCertificateYes')], ["false", t('catalogCertificateNo')]]} />
          <FilterInput label={t('catalogLaboratory')} name="laboratory" params={searchParams} update={update} />
          <FilterInput label={t('catalogCollectionSlug')} name="collection" params={searchParams} update={update} />
          <FilterInput label={t('catalogCategorySlug')} name="category" params={searchParams} update={update} />
        </div>
        {filters.length > 0 && <div className="active-filters">
          <p>{t('catalogActiveFilters')}</p>
          <ul>{filters.map(([name, value]) => <li key={`${name}-${value}`}><button type="button" onClick={() => update(name, '')}>{name}: {value} ×</button></li>)}</ul>
          <button type="button" className="catalog-button" onClick={() => setSearchParams(new URLSearchParams())}>{t('catalogClearFilters')}</button>
        </div>}
      </details>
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
              <button className="catalog-button" disabled={page === 0}
                onClick={() => update('page', String(page - 1))}>{t('catalogPrevious')}</button>
              <p aria-live="polite">{t('catalogPageNumber', { page: page + 1 })}</p>
              <button className="catalog-button" disabled={page + 1 >= products.data.totalPages}
                onClick={() => update('page', String(page + 1))}>{t('catalogNext')}</button>
            </nav>}
          </>}
    </section>
  )
}

function FilterInput({ label, name, params, update, type = 'text', step = '0.001' }: {
  label: string; name: string; params: URLSearchParams; update: (name: string, value: string) => void; type?: string; step?: string
}) {
  return <label>{label}<input type={type} step={type === 'number' ? step : undefined} min={type === 'number' ? '0' : undefined}
    value={params.get(name) ?? ''} onChange={(event) => update(name, event.currentTarget.value)} /></label>
}

function FilterSelect({ label, value, onChange, options }: {
  label: string; value: string; onChange: (value: string) => void; options: string[][]
}) {
  return <label>{label}<select value={value} onChange={(event) => onChange(event.currentTarget.value)}>
    <option value="">—</option>{options.map(([key, text]) => <option key={key} value={key}>{text}</option>)}
  </select></label>
}
