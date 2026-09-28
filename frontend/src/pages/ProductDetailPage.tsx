import { useQuery } from '@tanstack/react-query'
import { useState } from 'react'
import { useTranslation } from 'react-i18next'
import { Link, useParams } from 'react-router'
import { CatalogRequestError, loadProduct, type ProductMedia } from '../features/catalog/api'
import { formatMoney, useDisplayCurrency } from '../features/catalog/currency'
import { GemologyDetails } from '../features/catalog/GemologyDetails'
import { usePageTitle } from '../hooks/usePageTitle'
import { usePageDescription } from '../hooks/usePageDescription'
import { ShoppingActions } from '../features/shopping/ShoppingActions'
import { CompareButton } from '../features/compare/CompareButton'
import { getProductFallbackImage } from '../features/catalog/productImage'

export function ProductDetailPage() {
  const { slug = '' } = useParams()
  const { t, i18n } = useTranslation()
  const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'
  const currency = useDisplayCurrency()
  const product = useQuery({
    queryKey: ['catalog-product', slug, locale],
    queryFn: ({ signal }) => loadProduct(slug, locale, signal),
    retry: false, gcTime: 0, staleTime: 0, refetchOnMount: 'always',
  })
  const data = !product.isFetching && product.isSuccess ? product.data : undefined
  const [activeMedia, setActiveMedia] = useState(0)
  const notFound = product.isError && product.error instanceof CatalogRequestError && product.error.status === 404
  const title = data ? `${data.seoTitle || data.name} — LDYN`
    : t(notFound ? 'catalogNotFoundDocumentTitle' : 'catalogDetailDocumentTitle')
  usePageTitle(title)
  usePageDescription(data?.seoDescription || data?.description || t('catalogIntroduction'))

  return (
    <section className="catalog-page product-detail" aria-labelledby="product-title">
      <Link className="catalog-back" to="/products">{t('catalogBack')}</Link>
      <div className="breadcrumb"><span>{t('homeLink')}</span><span aria-hidden="true">/</span><Link to="/products">{t('catalogTitle')}</Link><span aria-hidden="true">/</span><span>{data?.name ?? t('catalogDetailTitle')}</span></div>
      {data ? <>
        <div className="product-detail-layout">
          <div className="product-detail-media">
            {data.media && data.media.length > 0 ? <ProductMediaGallery media={data.media} productName={data.name} activeMedia={activeMedia} setActiveMedia={setActiveMedia} />
              : getProductFallbackImage(data) ? <div className="detail-art"><img src={getProductFallbackImage(data)} alt={data.name} loading="eager" decoding="async" /></div>
                : <div className="detail-art" aria-hidden="true"><span>LDYN</span><strong>◇</strong></div>}
            <p className="media-caption">{t('catalogMediaCaption')}</p>
          </div>
          <header className="catalog-heading product-detail-heading">
            <p className="eyebrow"><span aria-hidden="true">✦</span> LDYN / 03</p>
            <h1 id="product-title">{data.name}</h1>
            <p className="product-price">{formatMoney(data.price.amount, locale, currency)}</p>
            {data.availability && <div className="product-status"><p className={`availability availability-large availability-${data.availability.toLowerCase()}`}><span aria-hidden="true">●</span> {t(`availability_${data.availability}`)}</p>{data.availability !== 'AVAILABLE' && <p className="product-status-note">{t('shoppingUnavailable')}</p>}</div>}
            <p className="product-detail-note">{t('catalogDetailNote')}</p>
            <div className="detail-actions"><ShoppingActions product={data} /><div className="compare-action"><CompareButton product={data} /></div></div>
          </header>
        </div>
        <div className="product-information">
          <div><p className="eyebrow">{t('catalogDescriptionLabel')}</p><p className="product-description">{data.description}</p></div>
          <dl className="product-facts">
            <div><dt>{t('catalogSku')}</dt><dd>{data.sku}</dd></div>
            {data.categories.length > 0 && <div><dt>{t('catalogCategories')}</dt>
              <dd><ul>{data.categories.map((category) => <li key={category.id}>{category.name}</li>)}</ul></dd></div>}
            {data.collections.length > 0 && <div><dt>{t('catalogCollections')}</dt>
              <dd><ul>{data.collections.map((collection) => <li key={collection.id}>{collection.name}</li>)}</ul></dd></div>}
          </dl>
        </div>
        {data.media && data.media.length > 0 && <section className="product-media product-media-details" aria-labelledby="media-title"><h2 id="media-title">{t('catalogMediaTitle')}</h2><p className="gemology-source">{t('catalogMediaCaption')}</p></section>}
        {data.certificates && data.certificates.length > 0 && <section className="certificate-summary" aria-labelledby="certificate-title">
          <h2 id="certificate-title">{t('catalogCertificateTitle')}</h2>
          <p className="gemology-source">{t('catalogCertificateNote')}</p>
          <ul>{data.certificates.map((certificate) => <li key={certificate.id}>{certificate.metadata?.laboratory} — {certificate.metadata?.reportNumber}</li>)}</ul>
        </section>}
        <GemologyDetails gemology={data.gemology} jewelry={data.jewelry} />
      </> : <div className="catalog-feedback">
        <h1 id="product-title">{t(notFound ? 'catalogNotFoundTitle' : 'catalogDetailTitle')}</h1>
        {product.isFetching || product.isPending ? <p role="status">{t('catalogLoading')}</p>
          : notFound ? <p>{t('catalogNotFoundDescription')}</p>
            : <>
              <p role="alert">{t('catalogError')}</p>
              <button className="catalog-button" onClick={() => void product.refetch()}>{t('catalogRetry')}</button>
            </>}
      </div>}
    </section>
  )
}

function ProductMediaGallery({ media, productName, activeMedia, setActiveMedia }: {
  media: ProductMedia[]; productName: string; activeMedia: number; setActiveMedia: (index: number) => void
}) {
  const { t } = useTranslation()
  const current = media[activeMedia] ?? media[0]!
  return <div className="product-gallery-shell">
    <div className="product-gallery-stage">
      {current.kind === 'VIDEO' ? <video controls preload="metadata" src={current.url} aria-label={current.alt_text ?? `${productName} ${activeMedia + 1}`} />
        : <img src={current.url} alt={current.alt_text ?? productName} loading={activeMedia === 0 ? 'eager' : 'lazy'} sizes="(max-width: 720px) 100vw, 62vw" decoding="async" />}
      {media.length > 1 && <>
        <button type="button" className="gallery-arrow gallery-arrow-prev" aria-label={t('catalogPreviousMedia')} onClick={() => setActiveMedia((activeMedia - 1 + media.length) % media.length)}>←</button>
        <button type="button" className="gallery-arrow gallery-arrow-next" aria-label={t('catalogNextMedia')} onClick={() => setActiveMedia((activeMedia + 1) % media.length)}>→</button>
      </>}
    </div>
    {media.length > 1 && <div className="product-gallery-thumbs" role="list" aria-label={t('catalogMediaTitle')}>
      {media.map((item, index) => <button key={item.id ?? item.url} type="button" className={index === activeMedia ? 'is-active' : ''} aria-label={`${productName} ${index + 1}`} aria-pressed={index === activeMedia} onClick={() => setActiveMedia(index)}>
        {item.kind === 'VIDEO' ? <span aria-hidden="true">▶</span> : <img src={item.url} alt="" loading="lazy" decoding="async" />}
      </button>)}
    </div>}
  </div>
}
