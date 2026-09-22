import { describe, expect, it } from 'vitest'
import { safeReturnTo } from '../../src/features/auth/returnTo'

describe('safeReturnTo', () => {
  it('keeps internal paths with query and hash', () => {
    expect(safeReturnTo('/checkout?step=address#summary')).toBe('/checkout?step=address#summary')
  })
  it('rejects external and protocol-relative destinations', () => {
    expect(safeReturnTo('https://evil.example/')).toBe('/')
    expect(safeReturnTo('//evil.example/')).toBe('/')
    expect(safeReturnTo('/\\evil.example')).toBe('/')
  })
})
