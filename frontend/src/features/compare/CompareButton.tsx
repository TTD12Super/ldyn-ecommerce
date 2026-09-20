import { useTranslation } from 'react-i18next'
import type { ProductSummary } from '../catalog/api'
import { MAX_COMPARE_PRODUCTS, useCompare } from './CompareContext'

export function CompareButton({ product }: { product: ProductSummary }) {
  const { t } = useTranslation(); const compare = useCompare(); const selected = compare.has(product.id)
  return <button type="button" className="catalog-button" disabled={!selected && compare.products.length >= MAX_COMPARE_PRODUCTS}
    onClick={() => selected ? compare.remove(product.id) : compare.add(product)}>
    {selected ? t('compareRemove') : t('compareAdd')}
  </button>
}
