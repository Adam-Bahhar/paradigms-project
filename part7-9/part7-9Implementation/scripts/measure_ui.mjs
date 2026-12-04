import { chromium } from '../frontend/node_modules/@playwright/test/index.mjs';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const root = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..');
const browser = await chromium.launch();
const results = [];
try {
  for (const width of [1440, 390]) {
    const page = await browser.newPage({ viewport: { width, height: 1000 } });
    await page.addInitScript(() => {
      window.__metrics = { cls: 0, lcp: 0, longTasks: [] };
      new PerformanceObserver(list => {
        for (const entry of list.getEntries()) if (!entry.hadRecentInput) window.__metrics.cls += entry.value;
      }).observe({ type: 'layout-shift', buffered: true });
      new PerformanceObserver(list => {
        for (const entry of list.getEntries()) window.__metrics.lcp = entry.startTime;
      }).observe({ type: 'largest-contentful-paint', buffered: true });
      new PerformanceObserver(list => {
        for (const entry of list.getEntries()) window.__metrics.longTasks.push(Math.round(entry.duration));
      }).observe({ type: 'longtask', buffered: true });
    });
    await page.goto(process.env.APP_URL || 'http://127.0.0.1:4300/jobs');
    await page.waitForLoadState('networkidle');
    await page.evaluate(() => document.fonts.ready);
    await page.waitForTimeout(500);
    const sample = await page.evaluate(() => ({
      ...window.__metrics,
      lcp: window.__metrics.lcp || null,
      transferBytes: performance.getEntriesByType('resource').reduce((n, r) => n + r.transferSize, 0),
      apiRequests: performance.getEntriesByType('resource').filter(r => r.name.includes('/api/')).map(r => new URL(r.name).pathname),
      bodyFontPx: parseFloat(getComputedStyle(document.body).fontSize),
      horizontalOverflow: document.documentElement.scrollWidth > innerWidth,
    }));
    results.push({ width, ...sample });
    await page.close();
  }
} finally {
  await browser.close();
}
fs.writeFileSync(path.join(root, 'evidence/ui-performance.json'), JSON.stringify({
  method: 'Headless Chromium, local Docker, one cold context per viewport; observations, not a Lighthouse score or network benchmark',
  results,
}, null, 2));
console.log(JSON.stringify(results, null, 2));
