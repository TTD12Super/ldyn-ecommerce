import { describe, expect, it } from 'vitest'
import { formatMoney } from '../../src/features/catalog/currency'
describe('display currency', () => {
  it('derives approximate USD from canonical VND without changing source amount', () => {
    expect(formatMoney(25_000_000, 'en', 'USD')).toContain('$1,000')
    expect(formatMoney(25_000_000, 'vi', 'VND')).toContain('25.000.000')
  })
})
