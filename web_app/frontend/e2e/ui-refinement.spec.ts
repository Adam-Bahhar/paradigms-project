import { test, expect, Page } from '@playwright/test';
import AxeBuilder from '@axe-core/playwright';
import fs from 'node:fs';
import path from 'node:path';
const evidence = path.resolve('../../docs/pdf_review/ui_refinement');
fs.mkdirSync(evidence, { recursive: true });
async function login(page: Page, role = 'candidate') {
  await page.goto('/login');
  await page.getByLabel('Email address', { exact: true }).fill(role + '@atelier.example.test');
  await page.getByLabel('Password', { exact: true }).fill('AtelierDemo2026!');
  await page.getByRole('button', { name: 'Sign in', exact: true }).click();
  await expect(page).not.toHaveURL(/login$/);
}
async function settled(page: Page) {
  await expect(page.locator('h1')).toBeVisible();
  await expect(page.getByText(/^Loading /)).toHaveCount(0);
}
test('mobile navigation, filters, results, focus and branding', async ({ page, request }) => {
  const errors: string[] = [];
  page.on('pageerror', (e) => errors.push(e.message));
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/jobs');
  await settled(page);
  await expect(page.locator('.job-filters')).toBeHidden();
  expect((await page.locator('.job-row').first().boundingBox())!.y).toBeLessThan(800);
  await page.getByRole('button', { name: 'Open navigation' }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await page.keyboard.press('Tab');
  expect(await page.locator(':focus').evaluate((e) => !!e.closest('[role=dialog]'))).toBeTruthy();
  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).toBeHidden();
  await expect(page.getByRole('button', { name: 'Open navigation' })).toBeFocused();
  await page.getByRole('button', { name: /^Filters/ }).click();
  await page.getByLabel('Location', { exact: true }).fill('Remote');
  await page.getByRole('button', { name: 'Apply filters', exact: true }).click();
  await expect(page.locator('.job-filters')).toBeHidden();
  await expect(page.locator('.filter-chip')).toContainText('Remote');
  await page.getByRole('button', { name: 'Remove Location filter' }).click();
  await expect(page.locator('.filter-chip')).toHaveCount(0);
  await page.screenshot({
    path: path.join(evidence, 'jobs-mobile.png'),
    fullPage: true,
    animations: 'disabled',
  });
  await expect(page.locator('.brand-image')).toHaveJSProperty('naturalWidth', 192);
  expect((await request.get('/brand/favicon-32.png')).status()).toBe(200);
  expect((await request.get('/favicon.ico')).status()).toBe(200);
  expect(errors).toEqual([]);
});
test('password visibility and helpful validation', async ({ page }) => {
  await page.goto('/login');
  await page.getByRole('button', { name: 'Sign in', exact: true }).click();
  await expect(page.getByText('Email address is required.')).toBeVisible();
  await expect(page.getByLabel('Email address', { exact: true })).toBeFocused();
  await page.getByLabel('Password', { exact: true }).fill('sample');
  await page.getByRole('button', { name: 'Show password', exact: true }).click();
  await expect(page.getByLabel('Password', { exact: true })).toHaveAttribute('type', 'text');
  await page.getByRole('button', { name: 'Hide password', exact: true }).click();
  await expect(page.getByLabel('Password', { exact: true })).toHaveAttribute('type', 'password');
  await expect(page.locator('main')).not.toContainText('UTF-8');
});
test('recruiter mobile cards and preview drawer', async ({ page }) => {
  await login(page, 'recruiter');
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/recruiter/applications');
  await settled(page);
  await expect(page.getByLabel('Filter job opening')).toBeVisible();
  await expect(page.locator('input[type=number]')).toHaveCount(0);
  expect(
    await page
      .locator('tbody tr')
      .first()
      .evaluate((e) => getComputedStyle(e).display),
  ).toBe('block');
  await page
    .getByRole('button', { name: /View applicant/ })
    .first()
    .click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await expect(
    page.getByRole('dialog').getByRole('link', { name: /Review|View full application/ }),
  ).toBeVisible();
  await page.screenshot({
    path: path.join(evidence, 'applicant-mobile-drawer.png'),
    fullPage: false,
    animations: 'disabled',
  });
  await page.keyboard.press('Escape');
  await expect(page.getByRole('dialog')).toBeHidden();
  await page.setViewportSize({ width: 1440, height: 1000 });
  await page.screenshot({
    path: path.join(evidence, 'recruiter-desktop.png'),
    fullPage: true,
    animations: 'disabled',
  });
});
test('notifications, progress and confirmation cancellation', async ({ page }) => {
  await login(page);
  await page.goto('/notifications');
  await settled(page);
  await expect(page.locator('main')).not.toContainText(
    /\d{4}-\d{2}-\d{2}T|is now INTERVIEW|is now SCREENING/,
  );
  await page.screenshot({
    path: path.join(evidence, 'notifications-desktop.png'),
    fullPage: true,
    animations: 'disabled',
  });
  const list = await (await page.request.get('/api/applications/mine')).json();
  const active = list.find((a: any) => !['HIRED', 'WITHDRAWN', 'REJECTED'].includes(a.status));
  expect(active).toBeTruthy();
  await page.goto('/applications/' + active.id);
  await settled(page);
  await expect(page.locator('[aria-current=step]')).toHaveCount(1);
  let writes = 0;
  page.on('request', (r) => {
    if (r.method() === 'POST' && r.url().endsWith('/withdraw')) writes++;
  });
  await page.getByRole('button', { name: 'Withdraw application', exact: true }).click();
  await expect(page.getByRole('alertdialog', { name: 'Withdraw this application?' })).toBeVisible();
  await expect(page.getByRole('alertdialog', { name: 'Withdraw this application?' })).toContainText(
    'cannot reapply',
  );
  await page.getByRole('button', { name: 'Keep unchanged', exact: true }).click();
  await expect(page.getByRole('alertdialog', { name: 'Withdraw this application?' })).toBeHidden();
  expect(writes).toBe(0);
  await page.setViewportSize({ width: 390, height: 844 });
  await page.screenshot({
    path: path.join(evidence, 'application-mobile.png'),
    fullPage: true,
    animations: 'disabled',
  });
  const rejected = list.find((a: any) => ['WITHDRAWN', 'REJECTED'].includes(a.status));
  if (rejected) {
    await page.goto('/applications/' + rejected.id);
    await settled(page);
    await expect(page.locator('.stages')).toHaveCount(0);
    await expect(page.locator('.notice')).toBeVisible();
  }
});
test('local deadline conversion without changing database', async ({ browser }) => {
  const ctx = await browser.newContext({ timezoneId: 'Europe/Bucharest' });
  const page = await ctx.newPage();
  await login(page, 'recruiter');
  const jobs = await (await page.request.get('/api/company/jobs')).json();
  const job = jobs.find((j: any) => j.status === 'DRAFT') || jobs[0];
  await page.goto('/recruiter/jobs/' + job.id + '/edit');
  await settled(page);
  await expect(page.getByRole('heading', { name: 'Compensation', exact: true })).toBeVisible();
  if (job.deadline) {
    const expected = await page.evaluate((instant) => {
      const d = new Date(instant);
      return new Date(d.getTime() - d.getTimezoneOffset() * 60000).toISOString().slice(0, 16);
    }, job.deadline);
    await expect(page.getByLabel('Application deadline', { exact: true })).toHaveValue(expected);
  }
  await page.getByLabel('Application deadline', { exact: true }).fill('2027-01-15T12:00');
  let body: any;
  await page.route('**/api/jobs/' + job.id, async (route) => {
    if (route.request().method() === 'PUT') {
      body = route.request().postDataJSON();
      await route.fulfill({ json: job });
    } else await route.continue();
  });
  await page.getByRole('button', { name: 'Save changes', exact: true }).click();
  await expect(page).toHaveURL(/recruiter\/jobs$/);
  expect(body.deadline).toBe('2027-01-15T10:00:00.000Z');
  await page.goto('/recruiter/jobs/new');
  await settled(page);
  await page.screenshot({
    path: path.join(evidence, 'job-editor-desktop.png'),
    fullPage: true,
    animations: 'disabled',
  });
  await ctx.close();
});
test('all role screens fit phone, tablet and desktop', async ({ browser }) => {
  test.setTimeout(240000);
  for (const role of ['candidate', 'recruiter']) {
    const ctx = await browser.newContext();
    const page = await ctx.newPage();
    const errors: string[] = [];
    page.on('pageerror', (e) => errors.push(e.message));
    await login(page, role);
    for (const width of [320, 390, 768, 1440]) {
      await page.setViewportSize({ width, height: 1000 });
      for (const route of role === 'candidate'
        ? [
            '/jobs',
            '/candidate/profile',
            '/candidate/applications',
            '/interviews',
            '/notifications',
            '/account',
          ]
        : [
            '/recruiter/company',
            '/recruiter/jobs',
            '/recruiter/jobs/new',
            '/recruiter/applications',
            '/interviews',
            '/notifications',
            '/account',
          ]) {
        await page.goto(route, { waitUntil: 'domcontentloaded' });
        await settled(page);
        await expect
          .poll(() => page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1), {
            message: role + ' ' + width + ' ' + route,
          })
          .toBeTruthy();
      }
    }
    expect(errors).toEqual([]);
    await ctx.close();
  }
});
test('WCAG AA audit of representative pages and navigation overlay', async ({ page }) => {
  const findings: any[] = [];
  for (const route of ['/jobs', '/login', '/register']) {
    await page.goto(route, { waitUntil: 'domcontentloaded' });
    await settled(page);
    findings.push({
      route,
      violations: (
        await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa']).analyze()
      ).violations,
    });
  }
  await login(page);
  for (const route of ['/candidate/profile', '/candidate/applications', '/notifications']) {
    await page.goto(route, { waitUntil: 'domcontentloaded' });
    await settled(page);
    findings.push({
      route,
      violations: (
        await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa']).analyze()
      ).violations,
    });
  }
  await page.setViewportSize({ width: 390, height: 844 });
  await page.getByRole('button', { name: 'Open navigation' }).click();
  findings.push({
    route: 'mobile navigation',
    violations: (
      await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa']).analyze()
    ).violations,
  });
  fs.writeFileSync(path.join(evidence, 'accessibility.json'), JSON.stringify(findings, null, 2));
  expect(
    findings.flatMap((f) =>
      f.violations.map((v: any) => ({
        route: f.route,
        id: v.id,
        nodes: v.nodes.map((n: any) => n.target),
      })),
    ),
  ).toEqual([]);
});
test('reduced motion and recoverable server failure', async ({ page }) => {
  await page.emulateMedia({ reducedMotion: 'reduce' });
  await page.goto('/jobs');
  await settled(page);
  expect(
    await page.locator('router-outlet + *').evaluate((e) => getComputedStyle(e).animationName),
  ).toBe('none');
  await page.route('**/api/jobs?*', (route) => route.abort());
  await page.reload();
  await expect(page.getByRole('alert')).toContainText('Cannot reach the server');
  await page.unroute('**/api/jobs?*');
  await page.getByRole('button', { name: 'Clear', exact: true }).click();
  await expect(page.locator('.job-row').first()).toBeVisible();
});

test('recruiter accessibility, applicant overlay and confirmation dialog', async ({ page }) => {
  await login(page, 'recruiter');
  const findings: any[] = [];
  for (const route of [
    '/recruiter/company',
    '/recruiter/jobs/new',
    '/recruiter/applications',
    '/interviews',
    '/account',
  ]) {
    await page.goto(route, { waitUntil: 'domcontentloaded' });
    await settled(page);
    findings.push({
      route,
      violations: (
        await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa']).analyze()
      ).violations,
    });
  }
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto('/recruiter/applications');
  await settled(page);
  await page
    .getByRole('button', { name: /View applicant/ })
    .first()
    .click();
  await expect(page.getByRole('dialog', { name: 'Applicant overview' })).toBeVisible();
  await expect
    .poll(() => page.evaluate(() => document.documentElement.scrollWidth <= innerWidth + 1))
    .toBeTruthy();
  findings.push({
    route: 'applicant preview',
    violations: (
      await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa']).analyze()
    ).violations,
  });
  await page.keyboard.press('Escape');
  await expect(page.getByRole('button', { name: /View applicant/ }).first()).toBeFocused();
  const list = await (await page.request.get('/api/company/applications')).json();
  const active = list.find((a: any) => !['HIRED', 'REJECTED', 'WITHDRAWN'].includes(a.status));
  await page.goto('/applications/' + active.id);
  await settled(page);
  await page.getByRole('button', { name: /Reject application/ }).click();
  await expect(page.getByRole('alertdialog', { name: 'Reject this application?' })).toBeVisible();
  findings.push({
    route: 'rejection confirmation',
    violations: (
      await new AxeBuilder({ page }).withTags(['wcag2a', 'wcag2aa', 'wcag21aa']).analyze()
    ).violations,
  });
  await page.getByRole('button', { name: 'Keep unchanged', exact: true }).click();
  fs.writeFileSync(
    path.join(evidence, 'recruiter-accessibility.json'),
    JSON.stringify(findings, null, 2),
  );
  expect(
    findings.flatMap((f) =>
      f.violations.map((v: any) => ({
        route: f.route,
        id: v.id,
        nodes: v.nodes.map((n: any) => n.target),
      })),
    ),
  ).toEqual([]);
});
