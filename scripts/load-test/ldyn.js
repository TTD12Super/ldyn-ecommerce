import http from 'k6/http';
import { check, group, sleep } from 'k6';

const baseUrl = (__ENV.BASE_URL || 'http://127.0.0.1:8080').replace(/\/$/, '');
const productSlug = __ENV.PRODUCT_SLUG || 'sample-product';
const checkoutId = __ENV.CHECKOUT_ID || '';
const email = __ENV.TEST_EMAIL || '';
const password = __ENV.TEST_PASSWORD || '';

export const options = {
  scenarios: {
    browse: { executor: 'ramping-vus', exec: 'browse', startVUs: 0, stages: stages(), gracefulRampDown: '10s' },
    authenticated: { executor: 'ramping-vus', exec: 'authenticated', startVUs: 0, stages: stages(), gracefulRampDown: '10s', startTime: '5s' },
  },
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<300'],
  },
};

function stages() {
  const vus = Number(__ENV.MAX_VUS || 10);
  const duration = __ENV.STAGE_DURATION || '30s';
  return [{ target: vus, duration }, { target: vus, duration }, { target: 0, duration }];
}

function get(path, tags = {}) {
  return http.get(`${baseUrl}${path}`, { tags, timeout: '10s' });
}

function assert(response, name, accepted = [200]) {
  check(response, { [`${name} responds`]: (r) => accepted.includes(r.status) });
}

export function browse() {
  group('browse and search', () => {
    assert(get('/api/v1/products?page=0&size=12', { flow: 'browse' }), 'product list');
    assert(get('/api/v1/products/facets', { flow: 'search' }), 'product facets');
    assert(get(`/api/v1/products/${encodeURIComponent(productSlug)}`, { flow: 'product' }), 'product detail', [200, 404]);
    assert(get('/api/v1/categories', { flow: 'browse' }), 'categories');
  });
  sleep(1);
}

export function authenticated() {
  if (!email || !password) {
    // Authenticated flows are opt-in so public load tests never need real credentials.
    sleep(1);
    return;
  }

  group('login and cart', () => {
    const csrf = get('/api/v1/auth/csrf', { flow: 'login' });
    const token = csrf.json('token');
    const login = http.post(`${baseUrl}/api/v1/auth/login`, JSON.stringify({ email, password }), {
      headers: { 'Content-Type': 'application/json', 'X-CSRF-TOKEN': token || '' },
      tags: { flow: 'login' },
    });
    assert(login, 'login', [200, 401, 403]);
    assert(get('/api/v1/cart', { flow: 'cart' }), 'cart', [200, 401]);
    if (checkoutId) assert(get(`/api/v1/checkout/${encodeURIComponent(checkoutId)}`, { flow: 'checkout' }), 'checkout', [200, 401, 404]);
  });
  sleep(1);
}
