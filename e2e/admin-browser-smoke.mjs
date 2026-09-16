import { chromium, expect } from '@playwright/test';
import { preview } from '../frontend/node_modules/vite/dist/node/index.js';
import { fileURLToPath } from 'node:url';
import { mkdir } from 'node:fs/promises';

const root = fileURLToPath(new URL('../frontend', import.meta.url));
const server = await preview({
  root, logLevel: 'silent',
  preview: { host: '127.0.0.1', port: 0, proxy: { '/api': { target: process.argv[2] } } },
});
const baseURL = `http://127.0.0.1:${server.httpServer.address().port}`;
const browser = await chromium.launch({
  ...(process.env.PLAYWRIGHT_CHANNEL === 'chrome' ? { channel: 'chrome' } : {}),
});
function ensure(condition, message) { if (!condition) throw new Error(message); }
async function api(page, method, path, body, csrf = true) {
  return page.evaluate(async ({ method, path, body, csrf }) => {
    const headers = { 'Content-Type': 'application/json' };
    if (method !== 'GET' && csrf) {
      const token = await (await fetch('/api/v1/auth/csrf', { credentials: 'include' })).json();
      headers[token.headerName] = token.token;
    }
    const response = await fetch(path, { method, credentials: 'include', headers,
      ...(body === undefined ? {} : { body: JSON.stringify(body) }),
    });
    const text = await response.text();
    return { status: response.status, body: text ? JSON.parse(text) : null };
  }, { method, path, body, csrf });
}
try {
  const customerContext = await browser.newContext();
  const adminContext = await browser.newContext();
  const customer = await customerContext.newPage();
  const admin = await adminContext.newPage();
  await customer.goto(`${baseURL}/admin`);
  await expect(customer.getByRole('heading', { name: 'Vui lòng đăng nhập để tiếp tục' })).toBeVisible();
  const login = await api(customer, 'POST', '/api/v1/auth/login', {
    email: 'user-browser@example.com', password: 'a customer passphrase1!',
  });
  ensure(login.status === 200, 'Customer login failed');
  const target = login.body.id;
  await customer.reload();
  await expect(customer.getByRole('heading', { name: 'Bạn không có quyền truy cập trang quản trị' })).toBeVisible();
  const artifacts = fileURLToPath(new URL('test-results/admin/', import.meta.url));
  await mkdir(artifacts, { recursive: true });
  await customer.screenshot({ path: `${artifacts}/user-denied.png` });
  await admin.goto(`${baseURL}/admin`);
  ensure((await api(admin, 'POST', '/api/v1/auth/login', {
    email: 'admin-browser@example.com', password: 'a customer passphrase1!',
  })).status === 200, 'Admin login failed');
  await admin.reload();
  await expect(admin.getByRole('heading', { name: 'LDYN Admin' })).toBeVisible();
  await expect(admin.getByText('Đăng nhập với: admin-browser@example.com')).toBeVisible();
  await admin.screenshot({ path: `${artifacts}/admin-allowed.png` });
  const path = `/api/v1/admin/users/${target}/roles/ADMIN`;
  ensure((await api(admin, 'POST', path, {}, false)).status === 403, 'CSRF missing accepted');
  ensure((await api(customer, 'POST', path, {})).status === 403, 'Customer self elevation accepted');
  ensure((await api(admin, 'POST', path, {})).status === 204, 'Admin assignment failed');
  await customer.reload();
  await expect(customer.getByRole('heading', { name: 'LDYN Admin' })).toBeVisible();
  ensure((await api(admin, 'DELETE', path)).status === 204, 'Admin revocation failed');
  await customer.reload();
  await expect(customer.getByRole('heading', { name: 'Bạn không có quyền truy cập trang quản trị' })).toBeVisible();
  ensure((await api(customer, 'GET', '/api/v1/admin/me')).status === 403, 'Revocation not enforced');
  const state = await admin.evaluate(() => ({ cookies: document.cookie, local: localStorage.length, session: sessionStorage.length }));
  ensure(!state.cookies.includes('LDYN_SESSION') && state.local === 0 && state.session === 0, 'Browser auth storage policy failed');
  console.log('PASS: admin browser authorization and role-management flow');
} catch (error) {
  console.error(`Admin browser smoke failed: ${error.name}: ${error.message}`);
  process.exitCode = 1;
} finally {
  await browser.close();
  await new Promise(resolve => server.httpServer.close(resolve));
}
