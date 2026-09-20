import { createContext, useContext } from 'react'
import type { ProductSummary } from '../catalog/api'

export const MAX_COMPARE_PRODUCTS = 4
export interface CompareValue { products: ProductSummary[]; add: (product: ProductSummary) => boolean; remove: (id: string) => void; clear: () => void; has: (id: string) => boolean }
export const CompareContext = createContext<CompareValue | null>(null)
export function useCompare() { const value = useContext(CompareContext); if (!value) throw new Error('CompareProvider is missing'); return value }
