import { describe, expect, it } from 'vitest'
import { formatVnd } from '../../src/features/catalog/formatPrice'

describe('canonical VND display', () => {
  it('formats whole đồng with Vietnamese separators and explicit currency', () => {
    expect(formatVnd(12500000, 'vi').replace(/\s/g, ' ')).toBe('12.500.000 VND')
  })

  it('changes presentation for English without converting the authoritative amount', () => {
    expect(formatVnd(12500000, 'en').replace(/\s/g, ' ')).toBe('VND 12,500,000')
    expect(formatVnd(1, 'en').replace(/\s/g, ' ')).toBe('VND 1')
  })
})
