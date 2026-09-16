import { QueryClient } from '@tanstack/react-query'
import { render, screen } from '@testing-library/react'
import { MemoryRouter } from 'react-router'
import { afterEach, describe, expect, it, vi } from 'vitest'
import { AppProviders } from '../../src/app/providers/AppProviders'
import { AppRoutes } from '../../src/app/router/AppRoutes'
import { createAppI18n } from '../../src/i18n'

function renderAdmin() {
  render(<AppProviders i18nInstance={createAppI18n()} queryClient={new QueryClient()}>
    <MemoryRouter initialEntries={['/admin']}><AppRoutes /></MemoryRouter>
  </AppProviders>)
}
afterEach(() => vi.unstubAllGlobals())
describe('admin route uses backend authorization', () => {
  it.each([
    [401, 'Vui lòng đăng nhập để tiếp tục'],
    [403, 'Bạn không có quyền truy cập trang quản trị'],
    [503, 'Không thể kiểm tra quyền truy cập. Vui lòng thử lại sau.'],
  ])('handles HTTP %s without rendering the admin shell', async (status, message) => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}', { status })))
    renderAdmin()
    expect(await screen.findByRole('heading', { name: message })).toBeVisible()
    expect(screen.queryByRole('heading', { name: 'LDYN Admin' })).not.toBeInTheDocument()
  })
  it('renders a safe identity only after backend approval', async () => {
    const fetch = vi.fn().mockResolvedValue(new Response(JSON.stringify({ id: 'id', email: 'admin@example.com', roles: ['USER', 'ADMIN'] })))
    vi.stubGlobal('fetch', fetch)
    renderAdmin()
    expect(await screen.findByRole('heading', { name: 'LDYN Admin' })).toBeVisible()
    expect(screen.getByText('Đăng nhập với: admin@example.com')).toBeVisible()
    expect(fetch).toHaveBeenCalledWith('/api/v1/admin/me', expect.objectContaining({ credentials: 'include', cache: 'no-store' }))
  })
  it('fails closed on a malformed success response', async () => {
    vi.stubGlobal('fetch', vi.fn().mockResolvedValue(new Response('{}')))
    renderAdmin()
    expect(await screen.findByRole('heading', { name: 'Không thể kiểm tra quyền truy cập. Vui lòng thử lại sau.' })).toBeVisible()
  })
})
