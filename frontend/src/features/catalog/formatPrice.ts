import type { CatalogLocale } from './api'

export function formatVnd(amount: number, locale: CatalogLocale): string {
  return new Intl.NumberFormat(locale === 'vi' ? 'vi-VN' : 'en-US', {
    style: 'currency', currency: 'VND', currencyDisplay: 'code', maximumFractionDigits: 0,
  }).format(amount)
}
