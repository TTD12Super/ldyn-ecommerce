import { useQueries } from '@tanstack/react-query'
import { useTranslation } from 'react-i18next'
import { Link } from 'react-router'
import { formatVnd } from '../features/catalog/formatPrice'
import { loadProduct } from '../features/catalog/api'
import type { ProductDetail } from '../features/catalog/api'
import { MAX_COMPARE_PRODUCTS, useCompare } from '../features/compare/CompareContext'
import { usePageTitle } from '../hooks/usePageTitle'

export function ComparePage() {
  const { t, i18n } = useTranslation(); const locale = i18n.resolvedLanguage === 'en' ? 'en' : 'vi'; usePageTitle(t('compareDocumentTitle'))
  const compare = useCompare(); const details = useQueries({ queries: compare.products.map(product => ({ queryKey: ['compare-product', product.slug, locale], queryFn: ({ signal }: { signal: AbortSignal }) => loadProduct(product.slug, locale, signal), retry: false })) })
  const value = (index: number, read: (data: NonNullable<typeof details[number]['data']>) => unknown) => { const data = details[index]?.data; if (!data) return details[index]?.isPending ? t('shoppingLoading') : '—'; const result = read(data); return typeof result === 'string' || typeof result === 'number' ? String(result) : '—' }
  return <section className="shopping-page compare-page" aria-labelledby="compare-title"><div className="breadcrumb"><span>{t('homeLink')}</span><span aria-hidden="true">/</span><span>{t('compareTitle')}</span></div><div className="shopping-heading"><div><p className="eyebrow"><span aria-hidden="true">✦</span> LDYN / 06</p><h1 id="compare-title">{t('compareTitle')}</h1></div><p>{t('compareLimit', { count: MAX_COMPARE_PRODUCTS })}</p></div>
    {compare.products.length === 0 ? <div className="empty-state shopping-empty"><span className="empty-mark" aria-hidden="true">◇</span><p>{t('compareEmpty')}</p><Link className="button button-secondary" to="/products">{t('catalogExplore')}</Link></div> : <>
      <button type="button" className="text-button compare-clear" onClick={compare.clear}>{t('compareClear')}</button>
      <div className="compare-table-wrap"><table className="compare-table"><caption className="visually-hidden">{t('compareTitle')}</caption><thead><tr><th scope="row">{t('compareAttribute')}</th>{compare.products.map(product => <th key={product.id} scope="col"><div className="compare-product-heading">{product.primaryMedia?.kind === 'IMAGE' && <img src={product.primaryMedia.url} alt="" loading="lazy" decoding="async" />}<div><button type="button" className="compare-remove" onClick={() => compare.remove(product.id)}>{t('compareRemove')}</button><strong>{product.name}</strong></div></div></th>)}</tr></thead>
        <tbody><tr><th scope="row">{t('comparePrice')}</th>{compare.products.map(product => <td key={product.id}>{formatVnd(product.price.amount, locale)}</td>)}</tr>
          {([['compareAvailability', (data: ProductDetail) => data.availability], ['compareJewelryType', (data: ProductDetail) => data.jewelry?.jewelryType], ['compareSpecies', (data: ProductDetail) => data.gemology?.species], ['compareColor', (data: ProductDetail) => data.gemology?.primaryColor], ['compareTransparency', (data: ProductDetail) => data.gemology?.transparency], ['compareTreatment', (data: ProductDetail) => data.gemology?.treatment], ['compareJadeClassification', (data: ProductDetail) => data.gemology?.jadeTreatmentClassification], ['compareOrigin', (data: ProductDetail) => data.gemology?.origin], ['compareDimensions', (data: ProductDetail) => data.jewelry?.innerDiameterMm ? `${data.jewelry.innerDiameterMm} mm` : undefined], ['compareWeight', (data: ProductDetail) => data.gemology?.stoneWeightCt ? `${data.gemology.stoneWeightCt} ct` : data.jewelry?.jewelryWeightG ? `${data.jewelry.jewelryWeightG} g` : undefined], ['compareCertificate', (data: ProductDetail) => data.certificates?.length ? data.certificates.map(item => item.metadata?.laboratory).filter(Boolean).join(', ') : undefined]] as const).map(([label, read]) => <tr key={label}><th scope="row">{t(label as never)}</th>{compare.products.map((product, index) => <td key={product.id}>{value(index, read)}</td>)}</tr>)}
        </tbody></table></div>
    </>}
  </section>
}
