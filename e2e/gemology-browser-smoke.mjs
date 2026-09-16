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
const artifacts = fileURLToPath(new URL('test-results/gemology/', import.meta.url));
await mkdir(artifacts, { recursive: true });

async function api(page, method, path, body, expected = 200) {
  const result = await page.evaluate(async ({ method, path, body }) => {
    const headers = { 'Content-Type': 'application/json' };
    if (method !== 'GET') {
      const csrf = await (await fetch('/api/v1/auth/csrf', { credentials: 'include' })).json();
      headers[csrf.headerName] = csrf.token;
    }
    const response = await fetch(path, { method, credentials: 'include', headers,
      ...(body === undefined ? {} : { body: JSON.stringify(body) }) });
    return { status: response.status, body: await response.json() };
  }, { method, path, body });
  expect(result.status, JSON.stringify(result.body)).toBe(expected);
  return result.body;
}
try {
  for (const [device, viewport] of [['desktop', { width: 1280, height: 900 }], ['mobile', { width: 390, height: 844 }]]) {
    const adminContext = await browser.newContext({ viewport });
    const guestContext = await browser.newContext({ viewport });
    const admin = await adminContext.newPage();
    const guest = await guestContext.newPage();
    const errors = [];
    admin.on('pageerror', error => errors.push(error.message));
    guest.on('pageerror', error => errors.push(error.message));
    await admin.goto(`${baseURL}/admin`);
    await api(admin, 'POST', '/api/v1/auth/login', { email: 'catalog-admin@example.com', password: 'a customer passphrase1!' });
    await admin.reload();
    await expect(admin.getByRole('heading', { name: 'LDYN Admin' })).toBeVisible();
    for (const type of ['BANGLE', 'NECKLACE']) {
      const slug = `gemology-${device}-${type.toLowerCase()}`;
      const product = await api(admin, 'POST', '/api/v1/admin/products', {
        sku: slug, slug, sellingPriceVnd: 28000000, categoryIds: [], collectionIds: [],
        translations: [
          { locale: 'vi', name: `Trang sức thử nghiệm ${type}`, description: 'Dữ liệu chỉ dùng trong kiểm thử.' },
          { locale: 'en', name: `Test jewelry ${type}`, description: 'Isolated test fixture.' },
        ],
      }, 201);
      const attributes = {
        gemology: { species: 'jadeite', transparency: 'TRANSLUCENT', jadeTreatmentClassification: 'A',
          stoneWeightCt: 12.125, comments: 'ADMIN-ONLY-CONTEXT', additionalAttributes: { specificGravity: 3.33 } },
        jewelry: type === 'BANGLE'
          ? { jewelryType: type, innerDiameterMm: 56.125, outerDiameterMm: 72, jewelryWeightG: 48.2 }
          : { jewelryType: type, necklaceLengthMm: 450, jewelryWeightG: 18.5, adjustable: false },
      };
      await api(admin, 'PUT', `/api/v1/admin/products/${product.id}/gemology`, attributes);
      const stored = await api(admin, 'GET', `/api/v1/admin/products/${product.id}/gemology`);
      expect(stored.gemology.species).toBe('jadeite');
      await guest.goto(`${baseURL}/products/${slug}`);
      await guest.getByRole('combobox').selectOption('vi');
      await expect(guest.getByRole('heading', { name: 'Không tìm thấy sản phẩm' })).toBeVisible();
      await api(guest, 'PUT', `/api/v1/admin/products/${product.id}/gemology`, attributes, 401);
      await api(admin, 'POST', `/api/v1/admin/products/${product.id}/publish`, {});
      await guest.reload();
      // A previous product may have left the guest in English.
      const language = guest.getByRole('combobox');
      await language.selectOption('vi');
      const gemology = guest.getByRole('region', { name: 'Đặc điểm đá' });
      await expect(gemology).toBeVisible();
      await expect(gemology.getByText('jadeite', { exact: true })).toBeVisible();
      await expect(gemology.getByText('12,125 ct', { exact: true })).toBeVisible();
      await expect(guest.getByText('Nguồn gốc', { exact: true })).toHaveCount(0);
      await expect(guest.getByText('ADMIN-ONLY-CONTEXT')).toHaveCount(0);
      await expect(guest.getByText('Số hạt', { exact: true })).toHaveCount(0);
      if (type === 'BANGLE') {
        await expect(guest.getByText('56,125 mm', { exact: true })).toBeVisible();
        await expect(guest.getByText('Chiều dài dây', { exact: true })).toHaveCount(0);
      } else {
        await expect(guest.getByText('450 mm', { exact: true })).toBeVisible();
        await expect(guest.getByText('Đường kính trong', { exact: true })).toHaveCount(0);
      }
      await expect.poll(() => guest.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
      await guest.screenshot({ path: `${artifacts}/${device}-${type}-vi.png`, fullPage: true });
      await language.selectOption('en');
      await expect(guest.getByRole('region', { name: 'Gemology' })).toBeVisible();
      await expect(guest.getByText('Translucent', { exact: true })).toBeVisible();
      await expect(guest.getByText('Information provided by LDYN; not a laboratory certificate.')).toBeVisible();
      if (type === 'BANGLE') await expect(guest.getByText('56.125 mm', { exact: true })).toBeVisible();
      else await expect(guest.getByText('Necklace length', { exact: true })).toBeVisible();
      await guest.screenshot({ path: `${artifacts}/${device}-${type}-en.png`, fullPage: true });
      const detail = await api(guest, 'GET', `/api/v1/products/${slug}`);
      expect(detail.gemology).not.toHaveProperty('comments');
      expect(detail.gemology).not.toHaveProperty('additionalAttributes');
      expect(detail.jewelry).not.toHaveProperty('createdAt');
    }
    expect(errors).toEqual([]);
    await adminContext.close();
    await guestContext.close();
    console.log(`PASS: gemology ${device} — ADMIN session/CSRF write, publish, VI/EN customer data, relevant measurements, privacy`);
  }
} finally {
  await browser.close();
  await new Promise(resolve => server.httpServer.close(resolve));
}
