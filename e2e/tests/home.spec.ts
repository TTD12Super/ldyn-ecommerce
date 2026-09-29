import { expect, test as base } from '@playwright/test';

const test = base.extend<{ browserDiagnostics: void }>({
  browserDiagnostics: [
    async ({ page, baseURL }, use) => {
      const errors: string[] = [];
      const unexpectedRequests: string[] = [];

      page.on('pageerror', (error) => errors.push(error.message));
      page.on('console', (message) => {
        if (message.type() === 'error') errors.push(message.text());
      });
      page.on('request', (request) => {
        const isApiRequest = ['fetch', 'xhr'].includes(request.resourceType());
        const isExternalRequest = new URL(request.url()).origin !== baseURL;
        if (isApiRequest || isExternalRequest) {
          unexpectedRequests.push(request.url());
        }
      });

      await use();

      expect(errors, 'The shell must not emit browser errors.').toEqual([]);
      expect(
        unexpectedRequests,
        'The bootstrap shell must not call business APIs or external services.',
      ).toEqual([]);
    },
    { auto: true },
  ],
});

test('opens the responsive home shell and switches between Vietnamese and English', async ({
  page,
}, testInfo) => {
  const response = await page.goto('/');

  expect(response?.ok()).toBe(true);
  await expect(page.locator('html')).toHaveAttribute('lang', 'vi');
  await expect(
    page.getByRole('heading', {
      level: 1,
      name: 'Vẻ đẹp tự nhiên, được trân trọng.',
    }),
  ).toBeVisible();
  await expect(page.getByRole('banner')).toBeVisible();
  await expect(page.getByRole('main')).toBeVisible();
  await expect(page.getByRole('contentinfo')).toBeVisible();
  await expect(page.getByRole('link', { name: 'LDYN', exact: true })).toBeVisible();
  await expect(page.getByRole('link', { name: 'Trang chủ', exact: true })).toHaveAttribute(
    'aria-current',
    'page',
  );
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth),
    )
    .toBe(true);

  const screenshotPath = testInfo.outputPath('home-vi.png');
  await page.screenshot({ path: screenshotPath, fullPage: true });
  await testInfo.attach('Vietnamese home shell', {
    path: screenshotPath,
    contentType: 'image/png',
  });

  await page.getByRole('combobox', { name: 'Ngôn ngữ', exact: true }).selectOption('en');
  await expect(page.locator('html')).toHaveAttribute('lang', 'en');
  await expect(
    page.getByRole('heading', {
      level: 1,
      name: 'Natural beauty, thoughtfully treasured.',
    }),
  ).toBeVisible();
  await expect(page.getByRole('link', { name: 'Home', exact: true })).toBeVisible();
  await expect
    .poll(() =>
      page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth),
    )
    .toBe(true);

  await page.getByRole('combobox', { name: 'Language', exact: true }).selectOption('vi');
  await expect(page.locator('html')).toHaveAttribute('lang', 'vi');
  await expect(
    page.getByRole('heading', {
      level: 1,
      name: 'Vẻ đẹp tự nhiên, được trân trọng.',
    }),
  ).toBeVisible();
});

test('handles a direct unknown URL and returns home through the router', async ({ page }) => {
  await page.route('**/api/v1/users/me', route => route.fulfill({ status: 401, contentType: 'application/json', body: '{}' }))
  await page.goto('/this-page-does-not-exist');

  await expect(
    page.getByRole('heading', { level: 1, name: 'Không tìm thấy trang' }),
  ).toBeVisible();
  await page.getByRole('combobox', { name: 'Ngôn ngữ', exact: true }).selectOption('en');
  await expect(page.getByRole('heading', { level: 1, name: 'Page not found' })).toBeVisible();
  await page.getByRole('link', { name: 'Back to home', exact: true }).click();

  await expect(page).toHaveURL('/');
  await expect(
    page.getByRole('heading', {
      level: 1,
      name: 'Natural beauty, thoughtfully treasured.',
    }),
  ).toBeVisible();
});

test('offers a keyboard skip link that focuses the main content', async ({ page }) => {
  await page.route('**/api/v1/users/me', route => route.fulfill({ status: 401, contentType: 'application/json', body: '{}' }))
  await page.goto('/');
  await page.keyboard.press('Tab');

  const skipLink = page.getByRole('link', { name: 'Đến nội dung chính', exact: true });
  await expect(skipLink).toBeFocused();
  await expect(skipLink).toBeInViewport();
  await expect(skipLink).toHaveAttribute('href', '#main-content');
  await page.keyboard.press('Enter');
  await expect(page.getByRole('main')).toBeFocused();
});
