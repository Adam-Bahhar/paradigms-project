import {test,expect} from '../../frontend/node_modules/@playwright/test/index.js';
import AxeBuilder from '../../frontend/node_modules/@axe-core/playwright/dist/index.js';
test('public pages remain readable and accessible at narrow widths',async({page})=>{
 for(const width of [360,390,768,1024,1440,1920]){
  await page.setViewportSize({width,height:1000});await page.goto('/jobs');await expect(page.locator('main h1')).toBeVisible();await expect(page.locator('.loading')).toHaveCount(0);
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1)).toBe(true);
  expect(await page.locator('body').evaluate(e=>parseFloat(getComputedStyle(e).fontSize))).toBeGreaterThanOrEqual(17);
 }
 for(const path of ['/jobs','/login','/register']){await page.goto(path);await expect(page.locator('main h1')).toBeVisible();await page.evaluate(async()=>{await document.fonts.ready;await Promise.all(document.getAnimations().filter(a=>a.effect?.getTiming().iterations!==Infinity).map(a=>a.finished.catch(()=>{})));});const results=await new AxeBuilder({page}).analyze();expect(results.violations.filter(v=>v.impact==='critical'||v.impact==='serious')).toEqual([]);}
 await page.emulateMedia({reducedMotion:'reduce'});await page.goto('/jobs');expect(await page.locator('.screen-enter').evaluate(e=>getComputedStyle(e).animationName)).toBe('none');
});
