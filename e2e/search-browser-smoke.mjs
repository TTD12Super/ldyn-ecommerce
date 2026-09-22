import { chromium, expect } from '@playwright/test';
import { preview } from '../frontend/node_modules/vite/dist/node/index.js';
import { fileURLToPath } from 'node:url';

const server = await preview({
  root: fileURLToPath(new URL('../frontend', import.meta.url)), logLevel: 'silent',
  preview: { host: '127.0.0.1', port: 0, proxy: { '/api': { target: process.argv[2] } } },
});
const baseURL = `http://127.0.0.1:${server.httpServer.address().port}`;
const browser = await chromium.launch({ ...(process.env.PLAYWRIGHT_CHANNEL === 'chrome' ? { channel: 'chrome' } : {}) });

try {
  for (const [device, viewport] of [['desktop', { width: 1280, height: 900 }], ['mobile', { width: 390, height: 844 }]]) {
    const context = await browser.newContext({ viewport }); const page = await context.newPage(); const errors = [];
    page.on('pageerror', error => errors.push(error.message));
    await page.goto(`${baseURL}/products`);
    await expect(page.getByRole('heading', { level: 1, name: 'Sản phẩm' })).toBeVisible();
    await page.getByRole('combobox', { name: 'Ngôn ngữ' }).selectOption('en');
    await expect(page.getByRole('heading', { level: 1, name: 'Products' })).toBeVisible();
    await page.getByRole('button', { name: 'Filters', exact: true }).click();
    await page.getByRole('searchbox', { name: 'Search products' }).fill('Emerald');
    await page.getByRole('searchbox', { name: 'Search products' }).press('Enter');
    await expect(page.getByRole('link', { name: 'Emerald jade bangle' })).toBeVisible();
    await expect(page.getByText('Emerald hidden draft')).toHaveCount(0);
    await expect(page.getByText('Emerald hidden archived')).toHaveCount(0);
    await page.getByRole('radio', { name: /Jadeite/ }).click();
    await expect(page.getByRole('radio', { name: /Jadeite/ })).toBeChecked();
    await page.getByRole('checkbox', { name: /Icy Glutinous/ }).click();
    await page.getByRole('checkbox', { name: /Yang green/ }).click();
    await page.locator('summary').filter({ hasText: 'Origin' }).click();
    await page.getByRole('checkbox', { name: /Myanmar/ }).click();
    await page.locator('summary').filter({ hasText: 'Treatment' }).click();
    await page.getByRole('checkbox', { name: /Type A/ }).click();
    await page.locator('summary').filter({ hasText: 'Product type' }).click();
    await page.getByRole('checkbox', { name: /Bangle/ }).click();
    await page.locator('summary').filter({ hasText: 'Size' }).click();
    await page.getByRole('spinbutton', { name: 'Inner diameter From' }).click();
    await page.getByRole('spinbutton', { name: 'Inner diameter From' }).pressSequentially('55');
    await page.getByRole('spinbutton', { name: 'Inner diameter From' }).press('Enter');
    await page.getByRole('spinbutton', { name: 'Inner diameter To' }).click();
    await page.getByRole('spinbutton', { name: 'Inner diameter To' }).pressSequentially('57');
    await page.getByRole('spinbutton', { name: 'Inner diameter To' }).press('Enter');
    await page.locator('summary').filter({ hasText: 'Price' }).click();
    await page.getByRole('textbox', { name: 'Price (VND) From' }).click();
    await page.getByRole('textbox', { name: 'Price (VND) From' }).pressSequentially('19000000');
    await page.getByRole('textbox', { name: 'Price (VND) From' }).press('Enter');
    await page.getByRole('textbox', { name: 'Price (VND) To' }).click();
    await page.getByRole('textbox', { name: 'Price (VND) To' }).pressSequentially('21000000');
    await page.getByRole('textbox', { name: 'Price (VND) To' }).press('Tab');
    await page.getByRole('combobox', { name: 'Sort' }).selectOption('sellingPriceVnd,asc');
    await expect(page.getByRole('link', { name: 'Emerald jade bangle' })).toBeVisible();
    await expect(page.getByRole('img', { name: 'Emerald jade bangle' })).toBeVisible();
    await expect.poll(() => page.getByRole('img', { name: 'Emerald jade bangle' }).evaluate(image => image.complete && image.naturalWidth > 0)).toBe(true);
    await expect(page).toHaveURL(/q=Emerald.*gemstoneType=JADEITE.*stoneGrade=NEP_BANG.*stoneColor=YANG_GREEN.*stoneOrigin=MYANMAR.*stoneTreatment=A.*productType=BANGLE.*innerDiameterMinMm=55.*innerDiameterMaxMm=57.*minPriceVnd=19000000.*maxPriceVnd=21000000/);
    await page.getByRole('searchbox', { name: 'Search products' }).fill('No match');
    await page.getByRole('searchbox', { name: 'Search products' }).press('Enter');
    await expect(page.getByRole('heading', { name: 'No matching products' })).toBeVisible();
    await page.goBack();
    await expect(page.getByRole('link', { name: 'Emerald jade bangle' })).toBeVisible();
    await page.goForward(); await expect(page.getByRole('heading', { name: 'No matching products' })).toBeVisible();
    await page.goBack(); await expect(page.getByRole('link', { name: 'Emerald jade bangle' })).toBeVisible();

    await page.locator('#product-filters').getByRole('button', { name: 'Clear filters' }).click();
    await page.getByRole('searchbox', { name: 'Search products' }).fill('');
    await page.getByRole('searchbox', { name: 'Search products' }).press('Enter');
    await expect(page.getByText('24 products', { exact: true })).toBeVisible();
    await page.getByRole('button', { name: 'Next' }).click();
    await expect(page).toHaveURL(/page=1/); await expect(page.getByText('Page 2')).toBeVisible();
    await page.getByRole('combobox', { name: 'Language' }).selectOption('vi');
    await expect(page.getByRole('heading', { level: 1, name: 'Sản phẩm' })).toBeVisible();
    expect(errors).toEqual([]); await context.close();
    console.log(`PASS: search ${device} URL state, filters, visibility, media, pagination and VI/EN`);
  }
} catch (error) {
  console.error(`Search browser smoke failed: ${error.name}: ${error.message}`); process.exitCode = 1;
} finally {
  await browser.close(); await new Promise(resolve => server.httpServer.close(resolve));
}
