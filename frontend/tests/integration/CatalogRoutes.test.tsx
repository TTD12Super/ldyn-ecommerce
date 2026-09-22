import { QueryClient } from '@tanstack/react-query'
import { act, render, screen, waitFor } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter, useLocation, useNavigate } from 'react-router'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AppProviders } from '../../src/app/providers/AppProviders'
import { AppRoutes } from '../../src/app/router/AppRoutes'
import type { ProductDetail, ProductPage } from '../../src/features/catalog/api'
import { createAppI18n } from '../../src/i18n'

const product: ProductDetail = {
  id: 'catalog-fixture', sku: 'TEST-001', slug: 'test-piece', status: 'PUBLISHED',
  name: 'Sản phẩm thử nghiệm', description: 'Mô tả thử nghiệm bằng tiếng Việt.',
  price: { amount: 12500000, currency: 'VND' },
  seoTitle: 'Tên SEO thử nghiệm', seoDescription: 'Mô tả SEO thử nghiệm.',
  categories: [{ id: 'category-fixture', slug: 'test-category', name: 'Danh mục thử nghiệm', description: '' }],
  collections: [{ id: 'collection-fixture', slug: 'test-collection', name: 'Bộ sưu tập thử nghiệm', description: '' }],
}

function page(items: ProductDetail[] = [product], currentPage = 0, totalElements = items.length): ProductPage {
  return { items, page: currentPage, size: 20, totalElements, totalPages: Math.ceil(totalElements / 20) }
}

const facets = {
  jewelryTypes: [{ value: 'BANGLE', label: 'Vòng kiềng', count: 2 }],
  species: [{ value: 'jadeite', label: 'Jadeite', count: 1 }],
  primaryColors: [{ value: 'green', label: 'Green', count: 1 }],
  transparencies: [{ value: 'TRANSLUCENT', label: 'Trong mờ', count: 1 }],
  treatments: [{ value: 'none', label: 'Không xử lý', count: 1 }],
  jadeClassifications: [{ value: 'A', label: 'A', count: 1 }],
  origins: [{ value: 'myanmar', label: 'Myanmar', count: 1 }],
  laboratories: [{ value: 'gia', label: 'GIA', count: 1 }],
  collections: [{ value: 'test-collection', label: 'Bộ sưu tập thử nghiệm', count: 1 }],
  categories: [{ value: 'test-category', label: 'Danh mục thử nghiệm', count: 1 }],
  availability: [{ value: 'AVAILABLE', label: 'Còn hàng', count: 1 }],
  hasCertificate: [{ value: 'true', label: 'Có chứng thư', count: 1 }],
  gemstones: [{ value: 'JADEITE', label: 'Phỉ thúy', count: 1 }, { value: 'RUBY', label: 'Ruby', count: 1 }, { value: 'EMERALD', label: 'Emerald', count: 0 }],
  grades: [{ value: 'NEP_BANG', label: 'Nếp băng', count: 1 }, { value: 'BANG', label: 'Băng', count: 0 }],
  colors: [{ value: 'YANG_GREEN', label: 'Dương lục', count: 1 }, { value: 'LAVENDER', label: 'Tím', count: 0 }, { value: 'GREEN_FLOATING_FLOWER', label: 'Lục phiêu hoa', count: 0 }],
  stoneOrigins: [{ value: 'MYANMAR', label: 'Myanmar', count: 1 }, { value: 'GUATEMALA', label: 'Guatemala', count: 0 }],
  stoneTreatments: [{ value: 'A', label: 'Loại A', count: 1 }, { value: 'B', label: 'Loại B', count: 0 }],
  productTypes: [{ value: 'BANGLE', label: 'Vòng kiềng', count: 2 }, { value: 'RING', label: 'Nhẫn', count: 0 }],
}

function json(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })
}

function NavigationProbe() {
  const location = useLocation()
  const navigate = useNavigate()
  return <><output data-testid="url">{location.search}</output><button onClick={() => { void navigate(-1) }}>Back</button><button onClick={() => { void navigate(1) }}>Forward</button></>
}

function renderCatalog(path = '/products', client = new QueryClient(), navigation = false) {
  return render(<AppProviders i18nInstance={createAppI18n()} queryClient={client}>
    <MemoryRouter initialEntries={[path]}>{navigation && <NavigationProbe />}<AppRoutes /></MemoryRouter>
  </AppProviders>)
}

afterEach(() => vi.unstubAllGlobals())

describe('catalog routes with router, Query and i18n providers', () => {
  it('connects the home entry point to a loading and then empty catalog', async () => {
    let respond: ((response: Response) => void) | undefined
    const fetch = vi.fn((url: string) => url.includes('/facets')
      ? Promise.resolve(json(facets))
      : new Promise<Response>((resolve) => { respond = resolve }))
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog('/')
    await user.click(screen.getByRole('link', { name: 'Xem sản phẩm' }))
    expect(screen.getByRole('heading', { level: 1, name: 'Sản phẩm' })).toBeVisible()
    expect(screen.getByRole('status')).toHaveTextContent('Đang tải sản phẩm…')
    expect(document.title).toBe('Sản phẩm — LDYN')
    act(() => { respond?.(json(page([]))) })
    expect(await screen.findByRole('heading', { name: 'Chưa có sản phẩm' })).toBeVisible()
    expect(screen.queryByRole('navigation', { name: 'Phân trang sản phẩm' })).not.toBeInTheDocument()
    expect(fetch).toHaveBeenCalledWith('/api/v1/products?locale=vi&page=0&size=20&sort=createdAt%2Cdesc',
      expect.objectContaining({ credentials: 'include', cache: 'no-store', signal: expect.any(AbortSignal) as AbortSignal }))
  })

  it('retries a failed list request without showing backend error internals', async () => {
    const fetch = vi.fn((url: string) => url.includes('/facets')
      ? Promise.resolve(json(facets))
      : Promise.resolve(json({ message: 'internal database detail' }, 503)))
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog()
    expect(await screen.findByRole('alert')).toHaveTextContent('Không thể tải sản phẩm. Vui lòng thử lại.')
    expect(screen.queryByText('internal database detail')).not.toBeInTheDocument()
    fetch.mockImplementationOnce(() => Promise.resolve(json(page())))
    await user.click(screen.getByRole('button', { name: 'Thử lại' }))
    expect(await screen.findByRole('link', { name: product.name })).toHaveAttribute('href', '/products/test-piece')
  })

  it('keeps unavailable products browseable with a stable no-media card', async () => {
    vi.stubGlobal('fetch', vi.fn().mockImplementation((url: string) => url.includes('/facets')
      ? Promise.resolve(json(facets))
      : Promise.resolve(json(page([{ ...product, availability: 'UNAVAILABLE' as const }])))))
    renderCatalog()
    const link = await screen.findByRole('link', { name: product.name })
    expect(link).toHaveAttribute('href', '/products/test-piece')
    expect(screen.getByText('Chưa có hình ảnh')).toBeVisible()
    expect(screen.getByText('Tạm hết')).toBeVisible()
    expect(screen.getByRole('button', { name: 'Hiện không khả dụng' })).toBeDisabled()
    expect(link.querySelector('button')).toBeNull()
  })

  it('requests pagination and supports keyboard activation of the next page', async () => {
    const fetch = vi.fn().mockImplementation((url: string) => {
      const currentPage = Number(new URL(url, 'http://localhost').searchParams.get('page'))
      return Promise.resolve(json(page([{ ...product, name: `Sản phẩm trang ${currentPage + 1}` }], currentPage, 21)))
    })
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog()
    expect(await screen.findByRole('link', { name: 'Sản phẩm trang 1' })).toBeVisible()
    expect(screen.getByRole('button', { name: 'Trang trước' })).toBeDisabled()
    screen.getByRole('button', { name: 'Trang sau' }).focus()
    await user.keyboard('{Enter}')
    expect(await screen.findByRole('link', { name: 'Sản phẩm trang 2' })).toBeVisible()
    expect(screen.getByRole('button', { name: 'Trang sau' })).toBeDisabled()
    expect(screen.getByText('Trang 2')).toBeVisible()
    expect(fetch).toHaveBeenLastCalledWith(expect.stringContaining('page=1'), expect.any(Object))
    await user.click(screen.getByRole('button', { name: 'Trang trước' }))
    expect(await screen.findByRole('link', { name: 'Sản phẩm trang 1' })).toBeVisible()
  })

  it('uses the URL as discovery state, resets pagination and renders primary media safely', async () => {
    const fetch = vi.fn().mockImplementation((url: string) => url.includes('/facets')
      ? Promise.resolve(json(facets))
      : Promise.resolve(json(page([{ ...product,
        primaryMedia: { kind: 'IMAGE', url: '/api/v1/assets/123e4567-e89b-12d3-a456-426614174000', alt_text: 'Vòng ngọc xanh' },
      }], 2, 41))))
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog('/products?q=jade&species=jadeite&gemstoneType=JADEITE&page=2')
    expect(await screen.findByRole('link', { name: product.name })).toBeVisible()
    expect(screen.getByRole('searchbox', { name: 'Tìm sản phẩm' })).toHaveValue('jade')
    expect(screen.queryByRole('region', { name: 'Bộ lọc' })).not.toBeInTheDocument()
    const filterIcon = screen.getByRole('button', { name: 'Bộ lọc' })
    expect(filterIcon).toHaveClass('filter-icon-button')
    expect(filterIcon.querySelector('.filter-icon')).toBeTruthy()
    expect(filterIcon).toHaveAttribute('aria-expanded', 'false')
    await user.click(filterIcon)
    expect(filterIcon).toHaveAttribute('aria-expanded', 'true')
    expect(screen.getByRole('region', { name: 'Bộ lọc' })).toBeVisible()
    expect(screen.getByRole('radio', { name: /Phỉ thúy/ })).toBeChecked()
    expect(screen.getByRole('img', { name: 'Vòng ngọc xanh' })).toHaveAttribute('loading', 'lazy')
    expect(fetch).toHaveBeenCalledWith(expect.stringMatching(/q=jade.*species=jadeite.*gemstoneType=JADEITE.*page=2.*locale=vi/), expect.any(Object))
    await user.click(screen.getByRole('checkbox', { name: /Vòng kiềng/ }))
    await waitFor(() => expect(fetch).toHaveBeenLastCalledWith(expect.stringContaining('productType=BANGLE'), expect.any(Object)))
    expect(fetch.mock.calls.at(-1)?.[0]).not.toContain('page=2')
    const callsBeforeClear = fetch.mock.calls.length
    await user.click(screen.getAllByRole('button', { name: 'Xóa bộ lọc' })[0]!)
    await waitFor(() => expect(fetch.mock.calls.slice(callsBeforeClear).some(([url]) => String(url).includes('/products?') && String(url).includes('q=jade'))).toBe(true))
    expect(fetch.mock.calls.slice(callsBeforeClear).some(([url]) => String(url).includes('/products?') && String(url).includes('species=jadeite'))).toBe(false)
  })

  it('loads gemstone facets by context and clears child values when switching stone', async () => {
    const fetch = vi.fn().mockImplementation((url: string) => url.includes('/facets')
      ? Promise.resolve(json(facets))
      : Promise.resolve(json(page())))
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog('/products?gemstoneType=JADEITE&stoneGrade=NEP_BANG&stoneColor=YANG_GREEN&stoneOrigin=MYANMAR&stoneTreatment=A&productType=BANGLE')
    await user.click(screen.getByRole('button', { name: 'Bộ lọc' }))
    await screen.findByRole('radio', { name: /Phỉ thúy/ })
    expect(screen.getByRole('radio', { name: /Phỉ thúy/ })).toBeChecked()
    expect(screen.getByRole('checkbox', { name: /Nếp băng/ })).toBeChecked()
    const colorOption = screen.getByRole('checkbox', { name: 'Lục phiêu hoa' }).closest('label')
    expect(colorOption).toHaveClass('color-facet-option')
    expect(colorOption?.querySelector('.color-swatch')).toBeTruthy()
    expect(fetch.mock.calls.some(([url]) => String(url).includes('facets?locale=vi%26gemstoneType=JADEITE')) || fetch.mock.calls.some(([url]) => String(url).includes('facets?locale=vi&gemstoneType=JADEITE'))).toBe(true)
    const callsBeforeSwitch = fetch.mock.calls.length
    await user.click(screen.getByRole('radio', { name: /Ruby/ }))
    await waitFor(() => expect(fetch.mock.calls.slice(callsBeforeSwitch).some(([url]) => String(url).includes('/facets?locale=vi&gemstoneType=RUBY'))).toBe(true))
    for (const field of ['stoneGrade', 'stoneColor', 'stoneOrigin', 'stoneTreatment', 'productType']) {
      expect(fetch.mock.calls.slice(callsBeforeSwitch).some(([url]) => String(url).includes(field + '='))).toBe(false)
    }
  })

  it('keeps fixed zero-count options visible and selectable', async () => {
    const fetch = vi.fn().mockImplementation((url: string) => url.includes('/facets')
      ? Promise.resolve(json(facets))
      : Promise.resolve(json(page())))
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog('/products?gemstoneType=JADEITE')
    await user.click(screen.getByRole('button', { name: 'Bộ lọc' }))
    await screen.findByRole('radio', { name: /Phỉ thúy/ })
    expect(screen.getByRole('radio', { name: /Emerald/ })).toBeEnabled()
    expect(screen.getByRole('checkbox', { name: /Băng/ })).toBeEnabled()
    expect(document.querySelectorAll('.facet-option small')).toHaveLength(0)
    expect(document.querySelectorAll('.facet-option.is-disabled')).toHaveLength(0)
    await user.click(screen.getByRole('checkbox', { name: /Băng/ }))
    await waitFor(() => expect(fetch.mock.calls.at(-1)?.[0]).toContain('stoneGrade=BANG'))
    const productTypeAccordion = [...document.querySelectorAll('summary')].find((summary) => summary.textContent?.includes('Loại sản phẩm'))
    await user.click(productTypeAccordion!)
    expect(screen.getByRole('checkbox', { name: /Nhẫn/ })).toBeEnabled()
  })

  it('treats a valid no-match combination as an empty result, not a filter error', async () => {
    vi.stubGlobal('fetch', vi.fn().mockImplementation((url: string) => url.includes('/facets')
      ? Promise.resolve(json(facets))
      : Promise.resolve(json(page([])))))
    renderCatalog('/products?gemstoneType=JADEITE&stoneGrade=BANG&productType=RING&minPriceVnd=5000000&maxPriceVnd=10000000')
    expect(await screen.findByText('0 sản phẩm')).toBeVisible()
    expect(screen.getByRole('heading', { name: 'Không có sản phẩm phù hợp' })).toBeVisible()
    expect(screen.getByText('Không có sản phẩm nào phù hợp với bộ lọc đã chọn.')).toBeVisible()
    expect(document.querySelector('.filter-panel-backdrop')).toBeNull()
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument()
  })

  it('toggles the filter area without clearing URL selections or active chips', async () => {
    vi.stubGlobal('fetch', vi.fn().mockImplementation((url: string) => url.includes('/facets') ? Promise.resolve(json(facets)) : Promise.resolve(json(page()))))
    const user = userEvent.setup()
    renderCatalog('/products?gemstoneType=JADEITE&stoneGrade=BANG', new QueryClient(), true)
    await screen.findByRole('link', { name: product.name })
    const filterIcon = screen.getByRole('button', { name: 'Bộ lọc' })
    expect(filterIcon).toHaveAttribute('aria-expanded', 'false')
    expect(screen.queryByRole('region', { name: 'Bộ lọc' })).not.toBeInTheDocument()
    expect(screen.getByText(/Phỉ thúy/)).toBeVisible()
    await user.click(filterIcon)
    expect(filterIcon).toHaveAttribute('aria-expanded', 'true')
    const sizeSummary = screen.getByText('Kích thước', { selector: 'summary' })
    const sizeDetails = sizeSummary.closest('details')
    expect(sizeDetails).not.toHaveAttribute('open')
    await user.click(sizeSummary)
    expect(sizeDetails).toHaveAttribute('open', '')
    await user.click(filterIcon)
    expect(filterIcon).toHaveAttribute('aria-expanded', 'false')
    expect(screen.queryByRole('region', { name: 'Bộ lọc' })).not.toBeInTheDocument()
    expect(screen.getByTestId('url')).toHaveTextContent('gemstoneType=JADEITE&stoneGrade=BANG')
    expect(screen.getByText(/Phỉ thúy/)).toBeVisible()
  })

  it('commits a free numeric size range on blur', async () => {
    const fetch = vi.fn().mockImplementation((url: string) => url.includes('/facets')
      ? Promise.resolve(json(facets))
      : Promise.resolve(json(page())))
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog('/products?productType=BANGLE')
    await user.click(screen.getByRole('button', { name: 'Bộ lọc' }))
    await screen.findByRole('region', { name: 'Bộ lọc' })
    const sizeAccordion = [...document.querySelectorAll('summary')].find((summary) => summary.textContent?.includes('Kích thước'))
    await user.click(sizeAccordion!)
    expect(screen.getByRole('group', { name: 'Kích thước' })).toBeVisible()
    const minimum = screen.getByRole('spinbutton', { name: /Kích thước Từ/ })
    await user.type(minimum, '52')
    await user.tab()
    await waitFor(() => expect(fetch.mock.calls.some(([url]) => String(url).includes('innerDiameterMinMm=52'))).toBe(true))
  })

  it('keeps size visible without gemstone selection and exposes price step controls', async () => {
    const fetch = vi.fn().mockImplementation((url: string) => url.includes('/facets') ? Promise.resolve(json(facets)) : Promise.resolve(json(page())))
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog('/products')
    await user.click(screen.getByRole('button', { name: 'Bộ lọc' }))
    await screen.findByRole('region', { name: 'Bộ lọc' })
    const sizeSummary = screen.getByText('Kích thước', { selector: 'summary' })
    expect(sizeSummary).toBeVisible()
    await user.click(sizeSummary)
    expect(screen.getByText('mm')).toBeVisible()
    expect(screen.getByRole('spinbutton', { name: 'Kích thước Từ' })).toBeVisible()
    expect(screen.getByRole('spinbutton', { name: 'Kích thước Đến' })).toBeVisible()
    await user.click(screen.getByRole('radio', { name: /Ruby/ }))
    expect(screen.getByText('Kích thước', { selector: 'summary' })).toBeVisible()
    await user.click(screen.getByText('Giá (VND)', { selector: 'summary' }))
    const minimum = screen.getByRole('textbox', { name: 'Giá (VND) Từ' })
    expect(screen.getByRole('button', { name: 'Tăng giá tối thiểu' })).toBeVisible()
    expect(screen.getByRole('button', { name: 'Giảm giá tối thiểu' })).toBeVisible()
    await user.click(screen.getByRole('button', { name: 'Tăng giá tối thiểu' }))
    expect(minimum).toHaveValue('100.000')
    await user.click(screen.getByRole('button', { name: 'Tăng giá tối thiểu' }))
    expect(minimum).toHaveValue('200.000')
    await user.click(screen.getByRole('button', { name: 'Giảm giá tối thiểu' }))
    expect(minimum).toHaveValue('100.000')
    await user.clear(minimum)
    await user.type(minimum, '15500000{Enter}')
    expect(minimum).toHaveValue('15.500.000')
    expect(fetch.mock.calls.some(([url]) => String(url).includes('minPriceVnd=15500000'))).toBe(true)
  })

  it('keeps free size values when switching to a compatible bead product type', async () => {
    const beadFacets = { ...facets, productTypes: [...facets.productTypes, { value: 'BEAD_BRACELET', label: 'Vòng hạt', count: 1 }] }
    vi.stubGlobal('fetch', vi.fn().mockImplementation((url: string) => url.includes('/facets') ? Promise.resolve(json(beadFacets)) : Promise.resolve(json(page()))))
    const user = userEvent.setup()
    renderCatalog('/products?innerDiameterMinMm=52&innerDiameterMaxMm=60', new QueryClient(), true)
    await user.click(screen.getByRole('button', { name: 'Bộ lọc' }))
    await screen.findByRole('region', { name: 'Bộ lọc' })
    await user.click(screen.getByText('Kích thước', { selector: 'summary' }))
    expect(screen.getByRole('spinbutton', { name: 'Kích thước Từ' })).toHaveValue(52)
    expect(screen.getByRole('spinbutton', { name: 'Kích thước Đến' })).toHaveValue(60)
    await user.click(screen.getByRole('checkbox', { name: 'Vòng hạt' }))
    expect(screen.getByTestId('url')).toHaveTextContent('beadDiameterMinMm=52&beadDiameterMaxMm=60')
    expect(screen.getByTestId('url')).not.toHaveTextContent('innerDiameterMinMm')
  })

  it('preserves both numeric bounds and commits Enter plus blur only once through Back/Forward', async () => {
    vi.stubGlobal('fetch', vi.fn().mockImplementation((url: string) => Promise.resolve(json(url.includes('/facets') ? facets : page()))))
    const user = userEvent.setup()
    renderCatalog('/products?productType=BANGLE&q=jade&sort=sellingPriceVnd,asc', new QueryClient(), true)
    await user.click(screen.getByRole('button', { name: 'Bộ lọc' }))
    await screen.findByRole('region', { name: 'Bộ lọc' })
    await user.click(screen.getByText('Kích thước', { selector: 'summary' }))
    const minimum = screen.getByRole('spinbutton', { name: 'Kích thước Từ' })
    const maximum = screen.getByRole('spinbutton', { name: 'Kích thước Đến' })
    expect(screen.getByText('mm')).toBeVisible()
    await user.type(minimum, '52{Enter}')
    await user.type(maximum, '58{Enter}')
    await user.tab()
    expect(minimum).toHaveValue(52)
    expect(maximum).toHaveValue(58)
    expect(screen.getByTestId('url')).toHaveTextContent('innerDiameterMinMm=52&innerDiameterMaxMm=58')
    await user.click(screen.getByRole('button', { name: 'Back' }))
    expect(screen.getByTestId('url')).toHaveTextContent('innerDiameterMinMm=52')
    expect(screen.getByTestId('url')).not.toHaveTextContent('innerDiameterMaxMm')
    await user.click(screen.getByRole('button', { name: 'Back' }))
    expect(screen.getByTestId('url')).not.toHaveTextContent('innerDiameterMinMm')
    await user.click(screen.getByRole('button', { name: 'Forward' }))
    await user.click(screen.getByRole('button', { name: 'Forward' }))
    const reopenedFilterIcon = screen.getByRole('button', { name: 'Bộ lọc' })
    if (reopenedFilterIcon.getAttribute('aria-expanded') !== 'true') await user.click(reopenedFilterIcon)
    await screen.findByRole('region', { name: 'Bộ lọc' })
    expect(screen.getByRole('spinbutton', { name: 'Kích thước Từ' })).toHaveValue(52)
    expect(screen.getByRole('spinbutton', { name: 'Kích thước Đến' })).toHaveValue(58)
    await user.click(screen.getByText('Giá (VND)', { selector: 'summary' }))
    await user.type(screen.getByRole('textbox', { name: 'Giá (VND) Từ' }), '1000000')
    await user.type(screen.getByRole('textbox', { name: 'Giá (VND) Đến' }), '2000000')
    await user.tab()
    expect(screen.getByTestId('url')).toHaveTextContent('minPriceVnd=1000000&maxPriceVnd=2000000')
    expect(screen.getByRole('textbox', { name: 'Giá (VND) Từ' })).toHaveAttribute('step', '100000')
    expect(screen.getByRole('textbox', { name: 'Giá (VND) Từ' })).toHaveValue('1.000.000')
    const search = screen.getByRole('searchbox', { name: 'Tìm sản phẩm' })
    await user.clear(search)
    await user.type(search, 'ruby{Enter}')
    await user.tab()
    await user.click(screen.getByRole('button', { name: 'Back' }))
    expect(search).toHaveValue('jade')
    await user.click(screen.getByRole('button', { name: 'Forward' }))
    expect(search).toHaveValue('ruby')
    const filterIconBeforeClear = screen.getByRole('button', { name: 'Bộ lọc' })
    if (filterIconBeforeClear.getAttribute('aria-expanded') !== 'true') await user.click(filterIconBeforeClear)
    await screen.findByRole('region', { name: 'Bộ lọc' })
    await user.click(screen.getAllByRole('button', { name: 'Xóa bộ lọc' })[0]!)
    expect(screen.getByTestId('url')).toHaveTextContent('?q=ruby&sort=sellingPriceVnd%2Casc')
    expect(screen.getByRole('textbox', { name: 'Giá (VND) Từ' })).toHaveValue('')
    expect(screen.getByRole('textbox', { name: 'Giá (VND) Đến' })).toHaveValue('')
  })

  it('recovers from an empty page after products have been archived', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json(page([], 2, 0))))
    renderCatalog('/products?page=2')
    expect(await screen.findByRole('heading', { name: 'Trang này chưa có sản phẩm' })).toBeVisible()
    expect(screen.getByRole('button', { name: 'Trang trước' })).toBeEnabled()
    expect(screen.getByRole('button', { name: 'Trang sau' })).toBeDisabled()
  })

  it('switches list and detail API locale, displays VND and exposes translated associations and SEO', async () => {
    const fetch = vi.fn().mockImplementation((url: string) => {
      const parsed = new URL(url, 'http://localhost')
      const data = parsed.searchParams.get('locale') === 'en'
        ? { ...product, name: 'Test piece', description: 'English test description.', seoTitle: 'Test SEO title', seoDescription: 'English SEO description.' }
        : product
      return Promise.resolve(json(parsed.pathname.endsWith('/test-piece') ? data : page([data])))
    })
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog()
    expect(await screen.findByRole('link', { name: product.name })).toBeVisible()
    expect(screen.getByText(/12\.500\.000\sVND/)).toBeVisible()
    await user.selectOptions(screen.getByRole('combobox', { name: 'Ngôn ngữ' }), 'en')
    expect(await screen.findByRole('link', { name: 'Test piece' })).toBeVisible()
    expect(screen.queryByRole('link', { name: product.name })).not.toBeInTheDocument()
    await user.click(screen.getByRole('link', { name: 'Test piece' }))
    expect(await screen.findByRole('heading', { level: 1, name: 'Test piece' })).toBeVisible()
    expect(screen.getByText(/VND\s12,500,000/)).toBeVisible()
    expect(screen.getByText('English test description.')).toBeVisible()
    expect(screen.getByText('Danh mục thử nghiệm')).toBeVisible()
    expect(screen.getByText('Bộ sưu tập thử nghiệm')).toBeVisible()
    expect(document.title).toBe('Test SEO title — LDYN')
    expect(document.querySelector('meta[name="description"]')).toHaveAttribute('content', 'English SEO description.')
    await user.selectOptions(screen.getByRole('combobox', { name: 'Language' }), 'vi')
    expect(await screen.findByRole('heading', { name: product.name })).toBeVisible()
    expect(document.title).toBe('Tên SEO thử nghiệm — LDYN')
    expect(document.querySelector('meta[name="description"]')).toHaveAttribute('content', 'Mô tả SEO thử nghiệm.')
    expect(fetch).toHaveBeenCalledWith('/api/v1/products/test-piece?locale=en', expect.any(Object))
  })

  it('shows a stable not-found page for unknown, draft or archived public slugs', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ code: 'PRODUCT_NOT_FOUND' }, 404)))
    renderCatalog('/products/unavailable')
    expect(await screen.findByRole('heading', { name: 'Không tìm thấy sản phẩm' })).toBeVisible()
    expect(document.title).toBe('Không tìm thấy sản phẩm — LDYN')
    expect(screen.getByRole('link', { name: 'Về danh sách sản phẩm' })).toHaveAttribute('href', '/products')
    expect(screen.queryByRole('button', { name: 'Thử lại' })).not.toBeInTheDocument()
  })

  it('shows a detail loading state and retries a network failure', async () => {
    let rejectRequest: ((reason: Error) => void) | undefined
    let productAttempts = 0
    vi.stubGlobal('fetch', vi.fn().mockImplementation((url: string) => {
      if (url.includes('/api/v1/users/me')) return Promise.resolve(json({}, 401))
      if (url.includes('/api/v1/products/test-piece') && productAttempts++ === 0) {
        return new Promise<Response>((_resolve, reject) => { rejectRequest = reject })
      }
      return Promise.resolve(json({ ...product, seoTitle: null, seoDescription: null }))
    }))
    const user = userEvent.setup()
    renderCatalog('/products/test-piece')
    expect(screen.getByRole('status')).toHaveTextContent('Đang tải sản phẩm…')
    act(() => { rejectRequest?.(new Error('network unavailable')) })
    expect(await screen.findByRole('alert')).toBeVisible()
    await user.click(screen.getByRole('button', { name: 'Thử lại' }))
    expect(await screen.findByRole('heading', { name: product.name })).toBeVisible()
    expect(document.title).toBe(`${product.name} — LDYN`)
    expect(document.querySelector('meta[name="description"]')).toHaveAttribute('content', product.description)
  })

  it('hides cached product content until a fresh visibility check succeeds', async () => {
    const client = new QueryClient()
    client.setQueryData(['catalog-product', 'test-piece', 'vi'], product)
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ code: 'PRODUCT_NOT_FOUND' }, 404)))
    renderCatalog('/products/test-piece', client)
    expect(screen.queryByRole('heading', { name: product.name })).not.toBeInTheDocument()
    expect(await screen.findByRole('heading', { name: 'Không tìm thấy sản phẩm' })).toBeVisible()
  })

  it('refetches the list when returning from a product that has since been archived', async () => {
    let archived = false
    const fetch = vi.fn().mockImplementation((url: string) => Promise.resolve(json(
      new URL(url, 'http://localhost').pathname.endsWith('/test-piece') ? product : page(archived ? [] : [product]),
    )))
    vi.stubGlobal('fetch', fetch)
    const user = userEvent.setup()
    renderCatalog()
    await user.click(await screen.findByRole('link', { name: product.name }))
    expect(await screen.findByRole('heading', { name: product.name })).toBeVisible()
    archived = true
    await user.click(screen.getByRole('link', { name: 'Về danh sách sản phẩm' }))
    expect(await screen.findByRole('heading', { name: 'Chưa có sản phẩm' })).toBeVisible()
    expect(screen.queryByRole('link', { name: product.name })).not.toBeInTheDocument()
    await user.click(screen.getByRole('link', { name: 'Trang chủ' }))
    await waitFor(() => expect(document.querySelector('meta[name="description"]')).not.toBeInTheDocument())
  })

  it.each([
    { ...product, status: 'DRAFT' },
    { ...product, price: { amount: 12500000, currency: 'USD' } },
    { ...product, price: { amount: 1.5, currency: 'VND' } },
  ])('fails safely on an invalid public product response', async (invalidProduct) => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(json({ ...page(), items: [invalidProduct] })))
    renderCatalog()
    expect(await screen.findByRole('alert')).toBeVisible()
    expect(screen.queryByRole('link', { name: product.name })).not.toBeInTheDocument()
  })
})
