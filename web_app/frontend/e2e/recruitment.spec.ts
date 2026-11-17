import { test, expect, Page } from '@playwright/test';
import path from 'node:path';
import fs from 'node:fs';

test('security boundary and keyboard navigation', async ({ page, request }) => {
  expect((await request.get('/api/auth/me')).status()).toBe(401);
  expect((await request.post('/api/auth/register', { data: { name: 'No CSRF' } })).status()).toBe(
    403,
  );
  const jobs = await request.get('/api/jobs');
  expect(jobs.status()).toBe(200);
  expect(await jobs.text()).not.toContain('passwordHash');
  await page.goto('/jobs');
  await page.keyboard.press('Tab');
  await expect(page.locator(':focus')).toHaveAttribute('href', '#main-content');
  await page.keyboard.press('Enter');
  await expect(page.getByRole('heading', { name: 'Job opportunities' })).toBeVisible();
});
const evidence = path.resolve(process.env['PLAYWRIGHT_EVIDENCE_DIR'] || path.resolve('../..', 'part1-6/q5/evidence'));
fs.mkdirSync(evidence, { recursive: true });
async function register(page: Page, email: string, role: string) {
  await page.goto('/register');
  await page
    .getByLabel('Full name')
    .fill(role === 'RECRUITER' ? 'Alex Recruiter' : 'Jamie Candidate');
  await page.getByLabel('Account type').selectOption(role);
  await page.getByLabel('Email address').fill(email);
  await page.getByLabel('Password', { exact: true }).fill('BrowserDemo2026!');
  await page.getByRole('button', { name: 'Create account', exact: true }).click();
  await expect(page).toHaveURL(/\/login(?:\?.*)?$/);
  await page.getByLabel('Email address').fill(email);
  await page.getByLabel('Password', { exact: true }).fill('BrowserDemo2026!');
  await page.getByRole('button', { name: 'Sign in', exact: true }).click();
  await expect(page).not.toHaveURL(/\/login(?:\?.*)?$/);
}
test('connected UI proof of concept, privacy, notifications and responsive layouts', async ({
  browser,
}) => {
  const tag = Date.now().toString();
  const rctx = await browser.newContext({ viewport: { width: 1440, height: 1050 } });
  const cctx = await browser.newContext({ viewport: { width: 1440, height: 1050 } });
  const r = await rctx.newPage(),
    c = await cctx.newPage();
  const errors: string[] = [];
  r.on('pageerror', (e) => errors.push(e.message));
  c.on('pageerror', (e) => errors.push(e.message));
  await register(r, `browser-r-${tag}@example.test`, 'RECRUITER');
  await expect(r).toHaveURL(/onboarding/);
  await r.getByLabel('Company name').fill('Northstar Atelier ' + tag);
  await r.getByLabel('Location', { exact: true }).fill('Bucharest');
  await r.getByRole('button', { name: 'Create company', exact: true }).click();
  await expect(r.locator('code')).toHaveText(/^[a-f0-9]{32}$/);
  await r.getByRole('link', { name: 'Continue to company roles' }).click();
  await r.getByRole('link', { name: 'Create a role' }).click();
  await r.getByLabel('Role title').fill('Junior Java Developer ' + tag);
  await r.getByLabel('Location', { exact: true }).fill('Bucharest');
  await r.getByLabel('Employment type', { exact: true }).selectOption('FULL_TIME');
  const deadline = new Date(Date.now() + 14 * 86400000).toISOString().slice(0, 16);
  await r.getByLabel('Application deadline', { exact: true }).fill(deadline);
  await r
    .getByLabel('Description', { exact: true })
    .fill('Build thoughtful software in a small collaborative team.');
  await r
    .getByLabel('Requirements', { exact: true })
    .fill('Java fundamentals and an interest in Spring Boot.');
  await r.getByRole('button', { name: 'Save draft' }).click();
  await expect(r).toHaveURL(/recruiter\/jobs$/);
  await r.getByRole('button', { name: 'Publish', exact: true }).last().click();
  await expect(r.getByText('Published', { exact: true }).last()).toBeVisible();
  await register(c, `browser-c-${tag}@example.test`, 'CANDIDATE');
  await c.goto('/candidate/profile');
  await c
    .getByLabel('Professional summary')
    .fill('Junior Java developer with a thoughtful approach.');
  await c.getByRole('button', { name: 'Save changes' }).click();
  await expect(c.getByText('Profile updated.', { exact: true })).toBeVisible();
  await c.locator('input[type=file]').setInputFiles(path.resolve('e2e/fixture_cv.pdf'));
  await expect(c.getByText('Ready to apply', { exact: true })).toBeVisible();
  await c.goto('/jobs');
  await c.getByLabel('Keyword', { exact: true }).fill(tag);
  await c.getByRole('button', { name: 'Search', exact: true }).click();
  await expect(c.locator('.job-row')).toHaveCount(1);
  await c.getByLabel('Sort jobs').selectOption('DEADLINE');
  await expect(c.locator('.job-row')).toHaveCount(1);
  await c.screenshot({
    animations: 'disabled',
    path: path.join(evidence, 'executive_jobs_desktop.png'),
    fullPage: true,
  });
  await c.getByRole('link', { name: 'View role' }).first().click();
  await c.getByRole('button', { name: 'Submit application' }).click();
  await expect(c).toHaveURL(/\/applications\/\d+$/);
  const applicationURL = c.url();
  await r.goto(applicationURL);
  await r.getByRole('button', { name: /Move to screening/ }).click();
  await expect(r.locator('.heading-row .badge')).toHaveText('Screening');
  await r.getByRole('button', { name: /Move to interview/ }).click();
  await expect(r.locator('.heading-row .badge')).toHaveText('Interview');
  await r.getByRole('button', { name: 'Schedule interview', exact: true }).click();
  const start = new Date(Date.now() + 3 * 3600000),
    end = new Date(start.getTime() + 45 * 60000);
  await r.getByLabel('Start (local time)', { exact: true }).fill(start.toISOString().slice(0, 16));
  await r.getByLabel('End (local time)', { exact: true }).fill(end.toISOString().slice(0, 16));
  await r.getByLabel('Time zone', { exact: true }).fill('UTC');
  await r
    .getByLabel('Meeting URL or location', { exact: true })
    .fill('https://example.test/meeting');
  await r.getByRole('button', { name: 'Save interview', exact: true }).click();
  await expect(r.getByRole('link', { name: 'View interview' })).toBeVisible();
  await c.goto(applicationURL);
  await expect(c.locator('.heading-row .badge')).toHaveText('Interview');
  await expect(c.getByText('Private recruiter feedback', { exact: false })).toHaveCount(0);
  await c.screenshot({
    animations: 'disabled',
    path: path.join(evidence, 'executive_application_desktop.png'),
    fullPage: true,
  });
  await r.goto('/recruiter/applications');
  await expect(r.getByRole('button', { name: /View applicant/ }).last()).toBeVisible();
  await r.screenshot({
    animations: 'disabled',
    path: path.join(evidence, 'executive_recruiter_desktop.png'),
    fullPage: true,
  });
  await c.goto('/notifications');
  await expect(c.getByText(/Interview scheduled:/).first()).toBeVisible();
  await c.getByRole('button', { name: 'Mark read' }).first().click();
  for (const width of [320, 768, 1440]) {
    await r.setViewportSize({ width, height: 1000 });
    for (const route of ['/recruiter/company', '/recruiter/jobs', '/recruiter/applications']) {
      await r.goto(route);
      await expect(r.locator('h1')).toBeVisible();
      await expect
        .poll(() => r.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1))
        .toBeTruthy();
    }
  }
  await c.setViewportSize({ width: 390, height: 844 });
  for (const route of ['/jobs', '/candidate/profile', new URL(applicationURL).pathname]) {
    await c.goto(route);
    await c.locator('main').waitFor();
    await expect
      .poll(() => c.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth + 1))
      .toBeTruthy();
  }
  await c.screenshot({
    animations: 'disabled',
    path: path.join(evidence, 'executive_application_mobile.png'),
    fullPage: true,
  });
  await c.goto(applicationURL);
  await c.getByRole('button', { name: 'Withdraw application', exact: true }).click();
  await c
    .getByRole('alertdialog', { name: 'Withdraw this application?' })
    .getByRole('button', { name: 'Withdraw application', exact: true })
    .click();
  await expect(c.locator('.heading-row .badge')).toHaveText('Withdrawn');
  await expect(c.locator('.interview-summary .badge')).toHaveText('Cancelled');
  expect(errors).toEqual([]);
  await rctx.close();
  await cctx.close();
});
test('time zone conversion rejects nonexistent and ambiguous local times', async () => {
  const { Temporal } = await import('@js-temporal/polyfill');
  expect(() =>
    Temporal.PlainDateTime.from('2027-03-28T03:30').toZonedDateTime('Europe/Bucharest', {
      disambiguation: 'reject',
    }),
  ).toThrow();
  expect(() =>
    Temporal.PlainDateTime.from('2026-10-25T03:30').toZonedDateTime('Europe/Bucharest', {
      disambiguation: 'reject',
    }),
  ).toThrow();
  const time = Temporal.PlainDateTime.from('2026-10-25T03:30');
  expect(
    time.toZonedDateTime('Europe/Bucharest', { disambiguation: 'earlier' }).epochMilliseconds,
  ).not.toBe(
    time.toZonedDateTime('Europe/Bucharest', { disambiguation: 'later' }).epochMilliseconds,
  );
});

test('readable responsive screens and reduced motion', async ({ page }) => {
  await page.goto('/login');
  await page.getByLabel('Email address').fill('candidate@atelier.example.test');
  await page.getByLabel('Password', { exact: true }).fill('AtelierDemo2026!');
  await page.getByRole('button', { name: 'Sign in', exact: true }).click();
  await expect(page).toHaveURL(/jobs$/);
  for (const width of [320, 768, 1440]) {
    await page.setViewportSize({ width, height: 1000 });
    for (const route of [
      '/jobs',
      '/candidate/profile',
      '/candidate/applications',
      '/interviews',
      '/notifications',
      '/account',
    ]) {
      await page.goto(route);
      await expect(page.locator('h1')).toBeVisible();
      await expect
        .poll(() => page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1))
        .toBeTruthy();
    }
  }
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.goto('/login');
  expect(
    await page
      .locator('input')
      .first()
      .evaluate((e) => parseFloat(getComputedStyle(e).fontSize)),
  ).toBeGreaterThanOrEqual(16);
  expect(
    await page
      .locator('nav a')
      .first()
      .evaluate((e) => parseFloat(getComputedStyle(e).fontSize)),
  ).toBeGreaterThanOrEqual(15);
  await page.screenshot({
    animations: 'disabled',
    path: path.join(evidence, 'executive_login_readable.png'),
    fullPage: true,
  });
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.goto('/jobs');
  await expect(page.locator('h1')).toBeVisible();
  expect(
    await page.locator('router-outlet + *').evaluate((e) => getComputedStyle(e).animationName),
  ).toBe('none');
  await page.screenshot({
    animations: 'disabled',
    path: path.join(evidence, 'executive_reduced_motion.png'),
    fullPage: true,
  });
});

test('network failure is visible and recoverable', async ({ page }) => {
  await page.route('**/api/jobs?*', (r) => r.abort());
  await page.goto('/jobs');
  await expect(page.getByRole('alert')).toContainText('Cannot reach the server');
  await page.unroute('**/api/jobs?*');
  await page.getByRole('button', { name: 'Clear', exact: true }).click();
  await expect(page.getByRole('heading', { name: 'Job opportunities' })).toBeVisible();
  await expect(page.getByRole('alert')).toHaveCount(0);
});
