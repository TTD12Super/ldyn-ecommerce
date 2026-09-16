import { chromium, expect } from '@playwright/test';
import { preview } from '../frontend/node_modules/vite/dist/node/index.js';
import { fileURLToPath } from 'node:url';
import { mkdir } from 'node:fs/promises';

const server = await preview({
  root: fileURLToPath(new URL('../frontend', import.meta.url)), logLevel: 'silent',
  preview: { host: '127.0.0.1', port: 0, proxy: { '/api': { target: process.argv[2] } } },
});
const baseURL = `http://127.0.0.1:${server.httpServer.address().port}`;
const browser = await chromium.launch({
  ...(process.env.PLAYWRIGHT_CHANNEL === 'chrome' ? { channel: 'chrome' } : {}),
});
const artifacts = fileURLToPath(new URL('test-results/catalog/', import.meta.url));
await mkdir(artifacts, { recursive: true });

async function api(page, method, path, body) {
  return page.evaluate(async ({ method, path, body }) => {
    const headers = { 'Content-Type': 'application/json' };
    if (method !== 'GET') {
      const token = await (await fetch('/api/v1/auth/csrf', { credentials: 'include' })).json();
      headers[token.headerName] = token.token;
    }
    const response = await fetch(path, { method, credentials: 'include', headers,
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    });
    return { status: response.status, body: await response.json() };
  }, { method, path, body });
}
function check(response, expected) {
  expect(response.status, `API response: ${JSON.stringify(response.body)}`).toBe(expected);
  return response.body;
}
async function noOverflow(page) {
  await expect.poll(() => page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
}
try {
  for (const [device, viewport] of [['desktop', { width: 1280, height: 900 }], ['mobile', { width: 390, height: 844 }]]) {
    const adminContext = await browser.newContext({ viewport });
    const guestContext = await browser.newContext({ viewport });
    const admin = await adminContext.newPage();
    const guest = await guestContext.newPage();
    const pageErrors = [];
    admin.on('pageerror', error => pageErrors.push(error.message));
    guest.on('pageerror', error => pageErrors.push(error.message));
    await admin.goto(`${baseURL}/admin`);
    check(await api(admin, 'POST', '/api/v1/auth/login', {
      email: 'catalog-admin@example.com', password: 'a customer passphrase1!',
    }), 200);
    await admin.reload();
    await expect(admin.getByRole('heading', { name: 'LDYN Admin' })).toBeVisible();

    const category = check(await api(admin, 'POST', '/api/v1/admin/categories', {
      slug: `bangles-${device}`, translations: [
        { locale: 'vi', name: 'Vòng tay', description: 'Danh mục kiểm thử' },
        { locale: 'en', name: 'Bangles', description: 'Test category' },
      ],
    }), 201);
    const collection = check(await api(admin, 'POST', '/api/v1/admin/collections', {
      slug: `selection-${device}`, translations: [
        { locale: 'vi', name: 'Bộ sưu tập tuyển chọn', description: '' },
        { locale: 'en', name: 'Selected pieces', description: '' },
      ],
    }), 201);
    const draft = {
      sku: `BROWSER-${device}`, slug: `catalog-browser-${device}`, sellingPriceVnd: 12500000,
      translations: [], categoryIds: [], collectionIds: [],
    };
    const product = check(await api(admin, 'POST', '/api/v1/admin/products', draft), 201);
    expect(product.status).toBe('DRAFT');
    await guest.goto(`${baseURL}/products/${draft.slug}`);
    await expect(guest.getByRole('heading', { name: 'Không tìm thấy sản phẩm' })).toBeVisible();
    check(await api(guest, 'GET', `/api/v1/products/${draft.slug}`), 404);
    const viName = `Vòng ngọc thử nghiệm ${device}`;
    const enName = `Test jade bangle ${device}`;
    check(await api(admin, 'PUT', `/api/v1/admin/products/${product.id}`, {
      ...draft, translations: [
        { locale: 'vi', name: viName, description: 'Nội dung sản phẩm dành riêng cho kiểm thử.', seoTitle: '', seoDescription: '' },
        { locale: 'en', name: enName, description: 'Product content used only for testing.', seoTitle: '', seoDescription: '' },
      ], categoryIds: [category.id], collectionIds: [collection.id],
    }), 200);
    expect(check(await api(admin, 'POST', `/api/v1/admin/products/${product.id}/publish`, {}), 200).status).toBe('PUBLISHED');

    await guest.goto(`${baseURL}/products`);
    await expect(guest.getByRole('heading', { level: 1, name: 'Sản phẩm' })).toBeVisible();
    const link = guest.getByRole('link', { name: viName, exact: true });
    await expect(link).toBeVisible();
    await expect(guest.getByText(new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND', currencyDisplay: 'code' }).format(12500000), { exact: true })).toBeVisible();
    await noOverflow(guest);
    await guest.screenshot({ path: `${artifacts}/list-${device}-vi.png`, fullPage: true });
    await link.focus();
    await expect(link).toBeFocused();
    await guest.keyboard.press('Enter');
    await expect(guest).toHaveURL(`${baseURL}/products/${draft.slug}`);
    await expect(guest.getByRole('heading', { level: 1, name: viName })).toBeVisible();
    await expect(guest.getByText('Vòng tay', { exact: true })).toBeVisible();
    await expect(guest.getByText('Bộ sưu tập tuyển chọn', { exact: true })).toBeVisible();
    await guest.getByRole('combobox', { name: 'Ngôn ngữ', exact: true }).selectOption('en');
    await expect(guest.getByRole('heading', { level: 1, name: enName })).toBeVisible();
    await expect(guest.getByText('Product content used only for testing.')).toBeVisible();
    await expect(guest.getByText('Bangles', { exact: true })).toBeVisible();
    await expect(guest.getByText(new Intl.NumberFormat('en-US', { style: 'currency', currency: 'VND', currencyDisplay: 'code' }).format(12500000), { exact: true })).toBeVisible();
    await expect(guest).toHaveTitle(`${enName} — LDYN`);
    await noOverflow(guest);
    await guest.screenshot({ path: `${artifacts}/detail-${device}-en.png`, fullPage: true });
    expect(check(await api(admin, 'POST', `/api/v1/admin/products/${product.id}/archive`, {}), 200).status).toBe('ARCHIVED');
    // Navigating away and back must not revive previously cached published data.
    await guest.goto(`${baseURL}/products`);
    await expect(guest.getByRole('heading', { name: 'Chưa có sản phẩm' })).toBeVisible();
    await expect(guest.getByRole('link', { name: viName, exact: true })).toHaveCount(0);
    await guest.goto(`${baseURL}/products/${draft.slug}`);
    await expect(guest.getByRole('heading', { name: 'Không tìm thấy sản phẩm' })).toBeVisible();
    check(await api(guest, 'GET', `/api/v1/products/${draft.slug}`), 404);
    expect(pageErrors).toEqual([]);
    await adminContext.close();
    await guestContext.close();
    console.log(`PASS: catalog ${device} lifecycle, bilingual storefront, VND and keyboard navigation`);
  }
} catch (error) {
  console.error(`Catalog browser smoke failed: ${error.name}: ${error.message}`);
  process.exitCode = 1;
} finally {
  await browser.close();
  await new Promise(resolve => server.httpServer.close(resolve));
}
