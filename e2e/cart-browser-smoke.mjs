import { chromium, expect } from '@playwright/test';
import { preview } from '../frontend/node_modules/vite/dist/node/index.js';
import { fileURLToPath } from 'node:url';

const server = await preview({
  root: fileURLToPath(new URL('../frontend', import.meta.url)), logLevel: 'silent',
  preview: { host: '127.0.0.1', port: 0, proxy: { '/api': { target: process.argv[2] } } },
});
const baseURL = `http://127.0.0.1:${server.httpServer.address().port}`;
const browser = await chromium.launch({ ...(process.env.PLAYWRIGHT_CHANNEL === 'chrome' ? { channel: 'chrome' } : {}) });
async function api(page, method, path, body) {
  return page.evaluate(async ({ method, path, body }) => {
    const headers = { 'Content-Type': 'application/json' };
    if (method !== 'GET') { const token = await (await fetch('/api/v1/auth/csrf', { credentials: 'include' })).json(); headers[token.headerName] = token.token; }
    const response = await fetch(path, { method, credentials: 'include', headers, ...(body === undefined ? {} : { body: JSON.stringify(body) }) });
    return { status: response.status, body: response.status === 204 ? null : await response.json() };
  }, { method, path, body });
}
try {
  const context = await browser.newContext({ viewport: { width: 390, height: 844 } });
  const page = await context.newPage();
  await page.goto(`${baseURL}/health`);
  expect((await api(page, 'POST', '/api/v1/auth/login', { email: 'cart-browser@example.com', password: 'a customer passphrase1!' })).status).toBe(200);
  await page.goto(`${baseURL}/products`);
  await expect(page.getByRole('heading', { name: 'Sản phẩm' })).toBeVisible();
  await page.getByRole('button', { name: 'Thêm vào giỏ' }).click();
  await expect(page.getByRole('button', { name: 'Đã thêm vào giỏ' })).toBeVisible();
  await Promise.all([
    page.waitForResponse((response) => response.url().includes('/api/v1/wishlist/items/') && response.request().method() === 'PUT' && response.status() === 200),
    page.getByRole('button', { name: 'Yêu thích' }).click(),
  ]);
  await page.getByRole('button', { name: 'Thêm so sánh' }).click();
  await page.getByRole('link', { name: 'Giỏ hàng' }).click();
  await expect(page.getByRole('heading', { name: 'Giỏ hàng' })).toBeVisible();
  expect(await page.locator('main').innerText()).toContain('Vòng ngọc trình duyệt');
  await page.getByRole('link', { name: 'Danh sách yêu thích' }).click();
  await expect(page.getByRole('heading', { name: 'Danh sách yêu thích' })).toBeVisible();
  expect(await page.locator('main').innerText()).toContain('Vòng ngọc trình duyệt');
  await page.getByRole('link', { name: 'So sánh sản phẩm' }).click();
  await expect(page.getByRole('heading', { name: 'So sánh sản phẩm' })).toBeVisible();
  await expect(page.getByRole('table')).toContainText('Vòng ngọc trình duyệt');
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= innerWidth)).toBe(true);
  console.log('PASS: cart wishlist compare browser flow');
} catch (error) {
  console.error(`Cart browser smoke failed: ${error.name}: ${error.message}`);
  process.exitCode = 1;
} finally { await browser.close(); await new Promise(resolve => server.httpServer.close(resolve)); }
