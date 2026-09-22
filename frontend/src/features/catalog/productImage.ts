import type { ProductSummary } from './api'

const imageByType = {
  bangle: '/images/jade-bangle-natural-02.jpg',
  bead_bracelet: '/images/jade-bangle-luminous-09.jpg',
  ring: '/images/jade-bangle-luminous-09.jpg',
  necklace: '/images/jade-bangle-lavender-04.jpg',
  pendant: '/images/jade-bangle-lavender-04.jpg',
  cabochon: '/images/jade-bangle-natural-02.jpg',
} as const

const imageByToken: Array<[string, string]> = [
  ['ruby', imageByType.ring],
  ['sapphire', imageByType.necklace],
  ['agate', imageByType.cabochon],
  ['nephrite', imageByType.bead_bracelet],
  ['pendant', imageByType.pendant],
  ['necklace', imageByType.necklace],
  ['bangle', imageByType.bangle],
  ['bracelet', imageByType.bead_bracelet],
  ['bead', imageByType.bead_bracelet],
  ['ring', imageByType.ring],
  ['jadeite', imageByType.bangle],
  ['phi-thuy', imageByType.bangle],
]

type ProductImageContext = Pick<ProductSummary, 'slug' | 'name'> & {
  gemology?: { species?: string | null } | null
  jewelry?: { jewelryType?: string | null } | null
}

export function getProductFallbackImage(product: ProductImageContext, fallback?: string): string | undefined {
  const text = `${product.slug} ${product.name} ${product.gemology?.species ?? ''}`.toLowerCase()
  const tokenMatch = imageByToken.find(([token]) => text.includes(token))
  if (tokenMatch) return tokenMatch[1]
  const jewelryType = product.jewelry?.jewelryType?.toLowerCase() ?? ''
  return imageByType[jewelryType as keyof typeof imageByType] ?? fallback
}

export function getProductTypeFallbackImage(type: string, fallback?: string): string | undefined {
  return imageByType[type.toLowerCase() as keyof typeof imageByType] ?? fallback
}
