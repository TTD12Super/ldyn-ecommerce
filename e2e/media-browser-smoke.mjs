import { chromium, expect } from '@playwright/test';
import { preview } from '../frontend/node_modules/vite/dist/node/index.js';
import { fileURLToPath } from 'node:url';

const server = await preview({ root: fileURLToPath(new URL('../frontend', import.meta.url)), logLevel: 'silent', preview: { host: '127.0.0.1', port: 0, proxy: { '/api': { target: process.argv[2] } } } });
const baseURL = `http://127.0.0.1:${server.httpServer.address().port}`;
const browser = await chromium.launch({ ...(process.env.PLAYWRIGHT_CHANNEL === 'chrome' ? { channel: 'chrome' } : {}) });
const png = Uint8Array.from(Buffer.from('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=', 'base64'));
async function api(page, method, path, body) {
  return page.evaluate(async ({ method, path, body, bytes }) => {
    const token = method === 'GET' ? null : await (await fetch('/api/v1/auth/csrf', { credentials: 'include' })).json();
    const headers = token ? { 'Content-Type': 'application/json', [token.headerName]: token.token } : {};
    const response = await fetch(path, { method, credentials: 'include', headers, body: body === undefined ? undefined : JSON.stringify(body) });
    return { status: response.status, body: response.headers.get('content-type')?.startsWith('application/json') ? await response.json() : await response.arrayBuffer() };
  }, { method, path, body, bytes: null });
}
async function binary(page, path) {
  return page.evaluate(async ({ path, bytes }) => {
    const token = await (await fetch('/api/v1/auth/csrf', { credentials: 'include' })).json();
    const response = await fetch(path, { method: 'PUT', credentials: 'include', headers: { 'Content-Type': 'image/png', [token.headerName]: token.token }, body: Uint8Array.from(bytes) });
    return response.status;
  }, { path, bytes: [...png] });
}
function ok(value, status) { expect(value.status).toBe(status); return value.body; }
try {
  for (const [device, viewport] of [['desktop', { width: 1280, height: 900 }], ['mobile', { width: 390, height: 844 }]]) {
    const adminContext = await browser.newContext({ viewport }); const guestContext = await browser.newContext({ viewport });
    const admin = await adminContext.newPage(); const guest = await guestContext.newPage();
    await admin.goto(`${baseURL}/admin`);
    ok(await api(admin, 'POST', '/api/v1/auth/login', { email: 'catalog-admin@example.com', password: 'a customer passphrase1!' }), 200);
    const slug = `media-browser-${device}`;
    const product = ok(await api(admin, 'POST', '/api/v1/admin/products', { sku: `MEDIA-${device}`, slug, sellingPriceVnd: 12500000, translations: [], categoryIds: [], collectionIds: [] }), 201);
    ok(await api(admin, 'PUT', `/api/v1/admin/products/${product.id}`, { sku: `MEDIA-${device}`, slug, sellingPriceVnd: 12500000, translations: [{ locale: 'vi', name: `Media ${device}`, description: 'Media browser test', seoTitle: '', seoDescription: '' }, { locale: 'en', name: `Media ${device}`, description: 'Media browser test', seoTitle: '', seoDescription: '' }], categoryIds: [], collectionIds: [] }), 200);
    const upload = ok(await api(admin, 'POST', `/api/v1/admin/products/${product.id}/media/uploads`, { purpose: 'PRODUCT_IMAGE', contentType: 'image/png', size: png.length, filename: 'browser.png' }), 200);
    expect(await binary(admin, `/api/v1/admin/uploads/${upload.id}/content`)).toBe(204);
    ok(await api(admin, 'POST', `/api/v1/admin/products/${product.id}/media/uploads/${upload.id}/finalize`, { kind: 'IMAGE', sortOrder: 0, primary: true, altText: { vi: 'Ảnh kiểm thử', en: 'Test image' } }), 200);
    ok(await api(admin, 'POST', `/api/v1/admin/products/${product.id}/publish`, {}), 200);
    await guest.goto(`${baseURL}/products/${slug}`);
    await expect(guest.getByRole('heading', { name: `Media ${device}` })).toBeVisible();
    await expect(guest.locator('.product-gallery img')).toHaveCount(1);
    await expect(guest.locator('.product-gallery img')).toHaveAttribute('alt', 'Ảnh kiểm thử');
    await expect(guest.locator('.product-gallery img')).toHaveJSProperty('complete', true);
    await adminContext.close(); await guestContext.close();
    console.log(`PASS: media browser ${device} upload, gallery and public asset`);
  }
} finally { await browser.close(); await new Promise(resolve => server.httpServer.close(resolve)); }
