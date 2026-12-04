import {test,expect} from '../../frontend/node_modules/@playwright/test/index.js';

test('network failure retry keeps job filters and unsaved form values',async({page})=>{
 await page.route('**/api/jobs?**',route=>route.abort());
 await page.goto('/jobs?keyword=Java&location=&employmentType=&sort=NEWEST&status=ALL');
 await expect(page.getByRole('alert')).toContainText('cannot reach the server');
 await expect(page.getByLabel('What are you looking for?')).toHaveValue('Java');
 await page.unroute('**/api/jobs?**');await page.getByRole('button',{name:'Search jobs'}).click();await expect(page.getByRole('alert')).toHaveCount(0);await expect(page.locator('.job-card').first()).toBeVisible();
 const csrf=await(await page.request.get('/api/auth/csrf')).json();await page.request.post('/api/auth/login',{data:{email:'emma.wilson@example.com',password:'DemoRecruit!2026'},headers:{[csrf.headerName]:csrf.token}});
 await page.goto('/candidate/profile');const summary=page.getByLabel('Professional summary',{exact:true});await expect(summary).not.toHaveValue('');const original=await summary.inputValue();await summary.fill('Unsaved text remains intact when saving fails.');
 await page.route('**/api/candidate/profile',route=>route.request().method()==='PUT'?route.abort():route.continue());await page.getByRole('button',{name:'Save profile',exact:true}).click();await expect(page.getByRole('alert')).toContainText('cannot reach the server');await expect(summary).toHaveValue('Unsaved text remains intact when saving fails.');
 page.once('dialog',d=>d.dismiss());await page.getByRole('link',{name:'Find a job',exact:true}).click();await expect(page).toHaveURL(/candidate\/profile/);await expect(summary).toHaveValue('Unsaved text remains intact when saving fails.');
 await summary.fill(original);page.once('dialog',d=>d.accept());await page.goto('/jobs');
});

test('typography respects increased text size and narrow reflow',async({page})=>{
 for(const width of [720,390]){
  await page.setViewportSize({width,height:1000});await page.goto('/jobs');await expect(page.locator('main h1')).toBeVisible();await expect(page.locator('.loading')).toHaveCount(0);
  await page.evaluate(()=>document.documentElement.style.fontSize='34px');
  expect(await page.getByLabel('What are you looking for?').evaluate(e=>parseFloat(getComputedStyle(e).fontSize))).toBeGreaterThanOrEqual(32);
  expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1),JSON.stringify(await page.evaluate(()=>({width:innerWidth,scroll:document.documentElement.scrollWidth,elements:[...document.querySelectorAll('body *')].filter(e=>e.getBoundingClientRect().right>innerWidth+1).slice(0,12).map(e=>({tag:e.tagName,class:e.className,right:e.getBoundingClientRect().right}))})))).toBe(true);
  await page.getByRole('button',{name:'Toggle navigation'}).click();await expect(page.getByRole('link',{name:'Sign in',exact:true})).toBeVisible();
 }
});
