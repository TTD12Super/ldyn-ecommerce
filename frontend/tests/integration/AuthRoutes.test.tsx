import { QueryClient } from '@tanstack/react-query'
import { render, screen, waitFor, within } from '@testing-library/react'
import userEvent from '@testing-library/user-event'
import { MemoryRouter } from 'react-router'
import { describe, expect, it, vi } from 'vitest'
import { AppProviders } from '../../src/app/providers/AppProviders'
import { AppRoutes } from '../../src/app/router/AppRoutes'
import { createAppI18n } from '../../src/i18n'

function renderRoute(path: string) {
  const queryClient = new QueryClient({ defaultOptions: { queries: { retry: false, gcTime: 0 } } })
  return render(<AppProviders i18nInstance={createAppI18n()} queryClient={queryClient}><MemoryRouter initialEntries={[path]}><AppRoutes /></MemoryRouter></AppProviders>)
}

function jsonResponse(body: unknown, status = 200) { return Promise.resolve(new Response(JSON.stringify(body), { status, headers: { 'Content-Type': 'application/json' } })) }
function requestUrl(input: RequestInfo | URL) { return typeof input === 'string' ? input : input instanceof URL ? input.toString() : input.url }

describe('customer authentication routes', () => {
  it('redirects a guest from checkout to login with a safe returnTo', async () => {
    vi.spyOn(globalThis, 'fetch').mockImplementation((input: RequestInfo | URL) => {
      if (requestUrl(input).includes('/api/v1/users/me')) return jsonResponse({}, 401)
      return jsonResponse({})
    })
    renderRoute('/checkout')
    expect(await screen.findByRole('heading', { name: 'Chào mừng trở lại' })).toBeVisible()
    expect(screen.getAllByRole('link', { name: 'Tạo tài khoản' }).some((link) => link.getAttribute('href') === '/register?returnTo=%2Fcheckout')).toBe(true)
    expect(screen.getByLabelText('Email')).toBeVisible()
    const footer = screen.getByRole('contentinfo')
    expect(within(footer).getByRole('link', { name: 'Đăng nhập' })).toHaveAttribute('href', '/login')
    expect(within(footer).getByRole('link', { name: 'Tạo tài khoản' })).toHaveAttribute('href', '/register')
    expect(within(footer).getByRole('link', { name: 'Quên mật khẩu?' })).toHaveAttribute('href', '/forgot-password')
  })

  it('shows a generic forgot-password confirmation', async () => {
    const user = userEvent.setup()
    vi.spyOn(globalThis, 'fetch').mockImplementation((input: RequestInfo | URL) => {
      if (requestUrl(input).includes('/api/v1/auth/csrf')) return jsonResponse({ headerName: 'X-CSRF-TOKEN', token: 'csrf-token-123456789' })
      if (requestUrl(input).includes('/api/v1/auth/password-reset/request')) return jsonResponse({ message: 'If the account is eligible, instructions will be sent' }, 202)
      return jsonResponse({}, 401)
    })
    renderRoute('/forgot-password')
    await user.type(screen.getByLabelText('Email'), 'customer@example.com')
    await user.click(screen.getByRole('button', { name: 'Gửi hướng dẫn' }))
    await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent('Nếu email này thuộc một tài khoản'))
  })

  it('sends a newly registered customer to verification instead of login', async () => {
    const user = userEvent.setup()
    vi.spyOn(globalThis, 'fetch').mockImplementation((input: RequestInfo | URL) => {
      if (requestUrl(input).includes('/api/v1/auth/csrf')) return jsonResponse({ headerName: 'X-CSRF-TOKEN', token: 'csrf-token-123456789' })
      if (requestUrl(input).includes('/api/v1/auth/register')) return jsonResponse({ id: 'customer-id', email: 'new@example.com', emailVerified: false, createdAt: '2026-09-22T00:00:00Z' }, 201)
      return jsonResponse({}, 401)
    })
    renderRoute('/register')
    await user.type(screen.getByLabelText('Email'), 'new@example.com')
    await user.type(screen.getByLabelText('Mật khẩu'), 'Password!123')
    await user.click(screen.getByRole('button', { name: 'Tạo tài khoản' }))
    expect(await screen.findByRole('heading', { name: 'Kiểm tra email của bạn' })).toBeVisible()
  })

  it('confirms a verification link without exposing the token in the UI', async () => {
    const user = userEvent.setup()
    const token = 'a'.repeat(43)
    vi.spyOn(globalThis, 'fetch').mockImplementation((input: RequestInfo | URL) => {
      if (requestUrl(input).includes('/api/v1/auth/csrf')) return jsonResponse({ headerName: 'X-CSRF-TOKEN', token: 'csrf-token-123456789' })
      if (requestUrl(input).includes('/api/v1/auth/email-verification/confirm')) return Promise.resolve(new Response(null, { status: 204 }))
      return jsonResponse({}, 401)
    })
    renderRoute(`/verify-email?token=${token}&email=customer@example.com`)
    await waitFor(() => expect(screen.getByRole('status')).toHaveTextContent('Xác minh thành công'))
    expect(screen.queryByText(token)).not.toBeInTheDocument()
    expect(screen.getByRole('link', { name: 'Quay lại đăng nhập' })).toHaveAttribute('href', '/login?email=customer%40example.com')
    await user.click(screen.getByRole('link', { name: 'Quay lại đăng nhập' }))
  })
})
