import { expect, test } from '@playwright/test'

const customer = {
  id: 'customer-1',
  email: 'customer@example.com',
  emailVerified: true,
  createdAt: '2026-01-01T00:00:00Z',
}

test.describe('customer authentication UI', () => {
  test('redirects a guest to login and returns to checkout after sign-in', async ({ page }) => {
    await page.route('**/api/v1/users/me', route => route.fulfill({ status: 401, contentType: 'application/json', body: '{}' }))
    await page.route('**/api/v1/auth/csrf', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify({ headerName: 'X-CSRF-TOKEN', token: 'csrf-token-123456789' }) }))
    await page.route('**/api/v1/auth/login', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify(customer) }))
    await page.route('**/api/v1/addresses', route => route.fulfill({ contentType: 'application/json', body: '[]' }))
    await page.route('**/api/v1/cart?locale=vi', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify({ items: [], total: { amount: 0, currency: 'VND' } }) }))

    await page.goto('/checkout')
    await expect(page).toHaveURL(/\/login\?returnTo=%2Fcheckout$/)
    if (test.info().project.name === 'chromium-mobile') {
      await page.getByRole('button', { name: 'Mở hoặc đóng điều hướng' }).click()
      await expect(page.locator('header').getByRole('link', { name: 'Đăng nhập' })).toBeVisible()
      await expect(page.locator('header').getByRole('link', { name: 'Tạo tài khoản' })).toBeVisible()
    }
    await page.getByLabel('Email').fill(customer.email)
    await page.getByRole('textbox', { name: /Mật khẩu/ }).fill('Secure!123')
    await page.getByRole('button', { name: 'Đăng nhập' }).click()

    await expect(page).toHaveURL(/\/checkout$/)
    await expect(page.getByRole('heading', { name: 'Địa chỉ giao hàng' })).toBeVisible()
  })

  test('confirms password recovery without revealing account existence', async ({ page }) => {
    await page.route('**/api/v1/users/me', route => route.fulfill({ status: 401, contentType: 'application/json', body: '{}' }))
    await page.route('**/api/v1/auth/csrf', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify({ headerName: 'X-CSRF-TOKEN', token: 'csrf-token-123456789' }) }))
    await page.route('**/api/v1/auth/password-reset/request', route => route.fulfill({ status: 202, contentType: 'application/json', body: JSON.stringify({ message: 'If the account is eligible, instructions will be sent' }) }))

    await page.goto('/forgot-password')
    await page.getByLabel('Email').fill('unknown@example.com')
    await page.getByRole('button', { name: 'Gửi hướng dẫn' }).click()
    await expect(page.getByRole('status')).toContainText('Nếu email này thuộc một tài khoản')
  })
})
