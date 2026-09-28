import { expect, test } from '@playwright/test'

const order = {
  id: 'order-1',
  orderNumber: 'LDYN-20260924-0001',
  customerId: 'customer-1',
  customerEmail: 'customer@example.com',
  status: 'READY_TO_SHIP',
  total: { amount: 12500000, currency: 'VND' },
  createdAt: '2026-09-24T08:00:00Z',
  itemCount: 1,
}

test('customer can open order history and an order detail', async ({ page }) => {
  await page.route('**/api/v1/users/me', route => route.fulfill({
    contentType: 'application/json',
    body: JSON.stringify({ id: 'customer-1', email: order.customerEmail, emailVerified: true, createdAt: order.createdAt }),
  }))
  await page.route('**/api/v1/orders', route => route.fulfill({ contentType: 'application/json', body: JSON.stringify([order]) }))
  await page.route('**/api/v1/orders/order-1', route => route.fulfill({
    contentType: 'application/json',
    body: JSON.stringify({
      ...order,
      checkoutId: 'checkout-1',
      paymentId: 'payment-1',
      paymentProvider: 'simulated',
      paymentReference: 'provider-1',
      subtotal: order.total,
      shippingFee: { amount: 0, currency: 'VND' },
      updatedAt: order.createdAt,
      confirmedAt: order.createdAt,
      completedAt: null,
      cancelledAt: null,
      items: [{ id: 'item-1', productId: 'product-1', quantity: 1, sku: 'LDYN-RING-01', name: 'Jade Ring', slug: 'jade-ring', unitPrice: order.total, lineTotal: order.total }],
      address: { recipientName: 'Nguyen Van A', phone: '0901234567', provinceName: 'Ha Noi', wardName: 'Ba Dinh', addressLine: '1 Ly Thuong Kiet', postalCode: null, label: null },
      statusHistory: [{ id: 'history-1', fromStatus: null, toStatus: 'CONFIRMED', actorType: 'SYSTEM', actorId: null, reason: 'PAYMENT_COMPLETED', createdAt: order.createdAt }],
    }),
  }))
  await page.route('**/api/v1/orders/order-1/shipment', route => route.fulfill({
    contentType: 'application/json',
    body: JSON.stringify({ id: 'shipment-1', orderId: 'order-1', provider: 'simulated', status: 'CREATED', trackingNumber: 'SPXVN123456', customerShippingFee: { amount: 0, currency: 'VND' }, updatedAt: order.createdAt, deliveredAt: null }),
  }))

  await page.goto('/orders')
  await expect(page.getByRole('heading', { name: 'Đơn hàng của tôi' })).toBeVisible()
  await expect(page.getByText(order.orderNumber)).toBeVisible()
  await page.getByRole('link', { name: 'Xem chi tiết' }).click()
  await expect(page).toHaveURL('/orders/order-1')
  await expect(page.getByRole('heading', { name: 'Chi tiết đơn hàng' })).toBeVisible()
  await expect(page.getByRole('heading', { name: 'Jade Ring' })).toBeVisible()
  await expect(page.getByText('SPXVN123456')).toBeVisible()
})
