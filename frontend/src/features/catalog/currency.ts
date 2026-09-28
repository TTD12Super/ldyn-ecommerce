export type DisplayCurrency = 'VND' | 'USD'
export const DEMO_USD_RATE = 25_000
export function readDisplayCurrency(): DisplayCurrency { return localStorage.getItem('ldyn-display-currency') === 'USD' ? 'USD' : 'VND' }
export function setDisplayCurrency(currency: DisplayCurrency) { localStorage.setItem('ldyn-display-currency', currency); window.dispatchEvent(new Event('ldyn-currency-change')) }
export function formatMoney(amountVnd: number, locale: 'vi' | 'en', currency: DisplayCurrency): string {
  if (currency === 'USD') return `≈ ${new Intl.NumberFormat(locale === 'vi' ? 'vi-VN' : 'en-US', { style: 'currency', currency: 'USD', maximumFractionDigits: 0 }).format(amountVnd / DEMO_USD_RATE)}`
  return new Intl.NumberFormat(locale === 'vi' ? 'vi-VN' : 'en-US', { style: 'currency', currency: 'VND', currencyDisplay: 'code', maximumFractionDigits: 0 }).format(amountVnd)
}
export function useDisplayCurrency() {
  const [currency, setCurrency] = React.useState<DisplayCurrency>(() => readDisplayCurrency())
  React.useEffect(() => { const sync = () => setCurrency(readDisplayCurrency()); window.addEventListener('ldyn-currency-change', sync); return () => window.removeEventListener('ldyn-currency-change', sync) }, [])
  return currency
}
import * as React from 'react'
