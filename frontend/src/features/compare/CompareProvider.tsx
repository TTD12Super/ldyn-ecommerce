import { useMemo, useState, type ReactNode } from 'react'
import { CompareContext, MAX_COMPARE_PRODUCTS } from './CompareContext'
import type { ProductSummary } from '../catalog/api'

export function CompareProvider({ children }: { children: ReactNode }) {
  const [products, setProducts] = useState<ProductSummary[]>([])
  const value = useMemo(() => ({
    products,
    add: (product: ProductSummary) => { if (products.some(value => value.id === product.id)) return true; if (products.length >= MAX_COMPARE_PRODUCTS) return false; setProducts([...products, product]); return true },
    remove: (id: string) => setProducts(products.filter(product => product.id !== id)),
    clear: () => setProducts([]),
    has: (id: string) => products.some(product => product.id === id),
  }), [products])
  return <CompareContext.Provider value={value}>{children}</CompareContext.Provider>
}
