import { render, screen } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { describe, expect, it } from 'vitest'
import type { ProductSummary } from '../../src/features/catalog/api'
import { MAX_COMPARE_PRODUCTS, useCompare } from '../../src/features/compare/CompareContext'
import { CompareProvider } from '../../src/features/compare/CompareProvider'

const products: ProductSummary[] = Array.from({ length: 5 }, (_, index) => ({
  id: `product-${index}`, sku: `SKU-${index}`, slug: `piece-${index}`, status: 'PUBLISHED', name: `Piece ${index}`,
  price: { amount: index + 1, currency: 'VND' },
}))

function Fixture() {
  const compare = useCompare()
  return <><output>{compare.products.length}</output>{products.map(product => <button key={product.id} onClick={() => compare.add(product)}>{product.id}</button>)}</>
}

describe('client-side compare selection', () => {
  it('deduplicates products and enforces the four-product cap', async () => {
    const user = userEvent.setup()
    render(<CompareProvider><Fixture /></CompareProvider>)
    for (const product of products.slice(0, MAX_COMPARE_PRODUCTS)) await user.click(screen.getByRole('button', { name: product.id }))
    expect(screen.getByText(String(MAX_COMPARE_PRODUCTS))).toBeVisible()
    await user.click(screen.getByRole('button', { name: 'product-0' }))
    expect(screen.getByText(String(MAX_COMPARE_PRODUCTS))).toBeVisible()
    await user.click(screen.getByRole('button', { name: 'product-4' }))
    expect(screen.getByText(String(MAX_COMPARE_PRODUCTS))).toBeVisible()
  })
})
