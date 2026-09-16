import { chromium } from '@playwright/test';
import { createInterface } from 'node:readline';

// Invoked only by AuthBrowserE2E with an isolated PostgreSQL/test-mailbox backend.
// Challenge tokens travel over stdin, never through a production endpoint or log.
const input = createInterface({ input: process.stdin });
const lines = input[Symbol.asyncIterator]();
const baseURL = process.argv[2];
const email = 'browser@example.com';
const password = 'browser customer passphrase1!';
function ensure(condition, message) {
  if (!condition) throw new Error(message);
}
async function challenge(purpose) {
  process.stdout.write(`${purpose}\n`);
  const next = await lines.next();
  ensure(!next.done, 'Test mailbox closed');
  return next.value;
}
const browser = await chromium.launch({
  ...(process.env.PLAYWRIGHT_CHANNEL === 'chrome' ? { channel: 'chrome' } : {}),
});
try {
  const context = await browser.newContext();
  const page = await context.newPage();
  await page.goto(`${baseURL}/api/v1/health`);
  async function api(method, path, body, csrf = true) {
    return page.evaluate(async ({ method, path, body, csrf }) => {
      const headers = { 'Content-Type': 'application/json' };
      if (method === 'POST' && csrf) {
        const response = await fetch('/api/v1/auth/csrf', { credentials: 'include' });
        const token = await response.json();
        headers[token.headerName] = token.token;
      }
      const response = await fetch(path, {
        method, headers, credentials: 'include',
        ...(body === undefined ? {} : { body: JSON.stringify(body) }),
      });
      const text = await response.text();
      return { status: response.status, body: text ? JSON.parse(text) : null };
    }, { method, path, body, csrf });
  }
  ensure((await api('GET', '/api/v1/users/me')).status === 401, 'Guest profile must be denied');
  ensure((await api('POST', '/api/v1/auth/register', { email, password }, false)).status === 403, 'Missing CSRF must fail');
  ensure((await api('POST', '/api/v1/auth/register', { email: '23232323sadasd', password })).status === 400, 'Malformed email must fail');
  ensure((await api('POST', '/api/v1/auth/register', { email, password })).status === 201, 'Registration must succeed');
  ensure((await api('POST', '/api/v1/auth/login', { email, password })).status === 401, 'Unverified login must fail');
  const verification = await challenge('VERIFY_EMAIL');
  ensure((await api('POST', '/api/v1/auth/email-verification/confirm', { token: verification })).status === 204, 'Verification must succeed');
  ensure((await api('POST', '/api/v1/auth/login', { email, password })).status === 200, 'Login must succeed');
  const session = (await context.cookies()).find(cookie => cookie.name === 'LDYN_SESSION');
  ensure(session?.httpOnly && session.sameSite === 'Lax' && session.path === '/', 'Session cookie policy failed');
  const browserState = await page.evaluate(() => ({
    cookies: document.cookie, local: localStorage.length, session: sessionStorage.length,
  }));
  ensure(!browserState.cookies.includes('LDYN_SESSION'), 'JavaScript can read session cookie');
  ensure(browserState.local === 0 && browserState.session === 0, 'Auth flow used browser storage');
  const profile = await api('GET', '/api/v1/users/me');
  ensure(profile.status === 200 && profile.body.email === email && profile.body.emailVerified, 'Profile must succeed');
  ensure(Object.keys(profile.body).sort().join(',') === 'createdAt,email,emailVerified,id', 'Profile exposes unexpected fields');
  ensure((await api('POST', '/api/v1/auth/password-reset/request', { email })).status === 202, 'Reset request must succeed');
  const reset = await challenge('RESET_PASSWORD');
  const replacement = 'replacement browser passphrase2!';
  ensure((await api('POST', '/api/v1/auth/password-reset/confirm', { token: reset, newPassword: replacement })).status === 204, 'Reset must succeed');
  ensure((await api('POST', '/api/v1/auth/login', { email, password })).status === 401, 'Old password still works');
  const replay = await browser.newContext();
  await replay.addCookies([session]);
  const replayPage = await replay.newPage();
  const denied = await replayPage.goto(`${baseURL}/api/v1/users/me`);
  ensure(denied.status() === 401, 'Reset did not revoke old session');
  await replay.close();
  ensure((await api('POST', '/api/v1/auth/login', { email, password: replacement })).status === 200, 'New password must work');
  const current = (await context.cookies()).find(cookie => cookie.name === 'LDYN_SESSION');
  ensure((await api('POST', '/api/v1/auth/logout', {})).status === 204, 'Logout must succeed');
  ensure((await api('GET', '/api/v1/users/me')).status === 401, 'Logout did not end authentication');
  await context.addCookies([current]);
  ensure((await api('GET', '/api/v1/users/me')).status === 401, 'Revoked cookie replay still works');
  ensure((await api('POST', '/api/v1/auth/logout', {})).status === 204, 'Repeated logout must be safe');
  process.stdout.write('PASS\n');
} catch (error) {
  // Only fixed assertion messages; no requests, cookies, tokens or browser traces.
  process.stderr.write(`Authentication browser smoke failed: ${error.name}\n`);
  process.exitCode = 1;
} finally {
  input.close();
  await browser.close();
}
