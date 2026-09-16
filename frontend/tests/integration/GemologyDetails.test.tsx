import { QueryClient } from '@tanstack/react-query'
import { render, screen, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { afterEach, expect, it, vi } from 'vitest'
import { AppProviders } from '../../src/app/providers/AppProviders'
import { AppRoutes } from '../../src/app/router/AppRoutes'
import { createAppI18n } from '../../src/i18n'
import { isGemology, isJewelry } from '../../src/features/catalog/gemology'

const product = {
  id: 'test', sku: 'GEM', slug: 'gem', status: 'PUBLISHED', name: 'Trang sức',
  description: 'Mô tả', seoTitle: null, seoDescription: null, categories: [], collections: [],
  price: { amount: 12500000, currency: 'VND' },
}
function open(details: object) {
  vi.stubGlobal('fetch', vi.fn().mockImplementation(() =>
    Promise.resolve(new Response(JSON.stringify({ ...product, ...details }), { status: 200 }))))
  return render(<AppProviders i18nInstance={createAppI18n()} queryClient={new QueryClient()}>
    <MemoryRouter initialEntries={['/products/gem']}><AppRoutes /></MemoryRouter>
  </AppProviders>)
}
afterEach(() => vi.unstubAllGlobals())

it('renders customer-safe jade and bangle data with explicit units in VI and EN', async () => {
  open({ gemology: { species: 'jadeite', primaryColor: 'green', transparency: 'TRANSLUCENT',
    jadeTreatmentClassification: 'B+C', stoneWeightCt: 12.125, origin: null, comments: 'INTERNAL', additionalAttributes: { secret: 'HIDDEN' } },
  jewelry: { jewelryType: 'BANGLE', innerDiameterMm: 56.125, jewelryWeightG: 48.2, adjustable: false } })
  const section = await screen.findByRole('region', { name: 'Đặc điểm đá' })
  expect(within(section).getByText('B+C')).toBeVisible()
  expect(within(section).getByText('Bán trong')).toBeVisible()
  expect(within(section).getByText('12,125 ct')).toBeVisible()
  expect(screen.getByText('56,125 mm')).toBeVisible()
  expect(screen.getByText('48,2 g')).toBeVisible()
  expect(screen.getByText('Không', { exact: true })).toBeVisible()
  expect(screen.queryByText('Nguồn gốc', { exact: true })).not.toBeInTheDocument()
  expect(screen.queryByText('Số hạt')).not.toBeInTheDocument()
  expect(screen.queryByText('INTERNAL')).not.toBeInTheDocument()
  expect(screen.queryByText('HIDDEN')).not.toBeInTheDocument()
  await userEvent.setup().selectOptions(screen.getByRole('combobox', { name: 'Ngôn ngữ' }), 'en')
  expect(await screen.findByRole('region', { name: 'Gemology' })).toBeVisible()
  expect(screen.getByText('Translucent')).toBeVisible()
  expect(screen.getByText('56.125 mm')).toBeVisible()
  expect(screen.getByText('Bangle', { exact: true })).toBeVisible()
  expect(screen.getByText('Information provided by LDYN; not a laboratory certificate.')).toBeVisible()
})

it.each([
  ['BEAD_BRACELET', { beadCount: 18, beadDiameterMm: 8 }, 'Số hạt', 'Đường kính trong'],
  ['RING', { ringSize: 'US 7', widthMm: 3 }, 'Cỡ nhẫn', 'Chiều dài dây'],
  ['NECKLACE', { necklaceLengthMm: 450, innerDiameterMm: 56 }, 'Chiều dài dây', 'Đường kính trong'],
  ['OTHER', { material: 'gold' }, 'Chất liệu', 'Số hạt'],
])('shows only relevant fields for %s', async (jewelryType, values, present, absent) => {
  open({ jewelry: { jewelryType, ...values } })
  const section = await screen.findByRole('region', { name: 'Trang sức và số đo' })
  expect(within(section).getByText(present)).toBeVisible()
  expect(within(section).queryByText(absent)).not.toBeInTheDocument()
})

it('omits empty attribute sections for existing products', async () => {
  open({ gemology: {}, jewelry: null })
  expect(await screen.findByRole('heading', { name: 'Trang sức' })).toBeVisible()
  expect(screen.queryByRole('region', { name: 'Đặc điểm đá' })).not.toBeInTheDocument()
  expect(screen.queryByRole('region', { name: 'Trang sức và số đo' })).not.toBeInTheDocument()
})

it('validates untrusted attribute responses and preserves error/retry behavior', async () => {
  expect(isGemology({ stoneWeightCt: '5 cm' })).toBe(false)
  expect(isGemology({ species: 'ruby', jadeTreatmentClassification: 'A' })).toBe(false)
  expect(isJewelry({ jewelryType: 'UNKNOWN' })).toBe(false)
  expect(isJewelry({ jewelryType: 'BEAD_BRACELET', beadCount: 1.5 })).toBe(false)
  open({ jewelry: { jewelryType: 'NECKLACE', necklaceLengthMm: -1 } })
  expect(await screen.findByRole('alert')).toBeVisible()
  expect(screen.getByRole('button', { name: 'Thử lại' })).toBeVisible()
  expect(screen.queryByRole('region', { name: 'Trang sức và số đo' })).not.toBeInTheDocument()
})
