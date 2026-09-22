import { describe, expect, it } from 'vitest'
import { getProductFallbackImage, getProductTypeFallbackImage } from '../../src/features/catalog/productImage'

const product = (slug: string, name = slug) => ({ id: slug, sku: slug, slug, status: 'PUBLISHED' as const, name, price: { amount: 1, currency: 'VND' as const } })

describe('product image fallbacks', () => {
  it('maps product content to matching local imagery', () => {
    expect(getProductFallbackImage(product('sample-ruby-vivid-red-ring'))).toBe('/images/jade-bangle-luminous-09.jpg')
    expect(getProductFallbackImage(product('sample-sapphire-blue-necklace'))).toBe('/images/jade-bangle-lavender-04.jpg')
    expect(getProductFallbackImage(product('sample-moss-agate-cabochon'))).toBe('/images/jade-bangle-natural-02.jpg')
  })

  it('keeps a caller fallback for unknown products and maps category imagery', () => {
    expect(getProductFallbackImage(product('test-piece'), '/images/fallback.jpg')).toBe('/images/fallback.jpg')
    expect(getProductTypeFallbackImage('BEAD_BRACELET')).toBe('/images/jade-bangle-luminous-09.jpg')
  })
})
