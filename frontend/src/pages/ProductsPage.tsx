import { useQuery } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link, useSearchParams } from 'react-router'
import { loadProducts } from '../features/catalog/api'
import { formatVnd } from '../features/catalog/formatPrice'
import { usePageTitle } from '../hooks/usePageTitle'
import { usePageDescription } from '../hooks/usePageDescription'

export function ProductsPage() {
  const { t, i18n } = useTranslation()
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const [searchParams, setSearchParams] = useSearchParams()
  const requestedPage = Number(searchParams.get('page') ?? '0')
  const page = Number.isSafeInteger(requestedPage) && requestedPage >= 0 ? requestedPage : 0
  const products = useQuery({
    queryKey: ['catalog-products', locale, page],
    queryFn: ({ signal }) => loadProducts(locale, page, signal),
    retry: false, gcTime: 0, staleTime: 0, refetchOnMount: 'always',
  })
  usePageTitle(t('catalogDocumentTitle'))
  usePageDescription(t('catalogIntroduction'))

  return (
    <section className="catalog-page" aria-labelledby="catalog-title">
      <header className="catalog-heading">
        <p className="eyebrow">LDYN</p>
        <h1 id="catalog-title">{t('catalogTitle')}</h1>
        <p>{t('catalogIntroduction')}</p>
      </header>
      {products.isFetching || products.isPending ? <p role="status" className="catalog-feedback">{t('catalogLoading')}</p>
        : products.isError ? <div className="catalog-feedback">
          <p role="alert">{t('catalogError')}</p>
          <button className="catalog-button" onClick={() => void products.refetch()}>{t('catalogRetry')}</button>
        </div>
          : <>
            {products.data.items.length === 0 ? <div className="catalog-feedback">
              <h2>{t(page === 0 ? 'catalogEmptyTitle' : 'catalogEmptyPageTitle')}</h2>
              <p>{t(page === 0 ? 'catalogEmptyDescription' : 'catalogEmptyPageDescription')}</p>
            </div> : <ul className="product-grid" aria-label={t('catalogTitle')}>
              {products.data.items.map((product) => <li key={product.id} className="product-card">
                <p className="product-sku">{product.sku}</p>
                <h2><Link to={`/products/${product.slug}`}>{product.name}</Link></h2>
                <p className="product-price">{formatVnd(product.price.amount, locale)}</p>
              </li>)}
            </ul>}
            {(products.data.totalPages > 1 || page > 0) && <nav className="catalog-pagination" aria-label={t('catalogPagination')}>
              <button className="catalog-button" disabled={page === 0}
                onClick={() => setSearchParams({ page: String(page - 1) })}>{t('catalogPrevious')}</button>
              <p aria-live="polite">{t('catalogPageNumber', { page: page + 1 })}</p>
              <button className="catalog-button" disabled={page + 1 >= products.data.totalPages}
                onClick={() => setSearchParams({ page: String(page + 1) })}>{t('catalogNext')}</button>
            </nav>}
          </>}
    </section>
  )
}
