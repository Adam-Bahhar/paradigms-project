import {test,expect} from '../../frontend/node_modules/@playwright/test/index.js';
import AxeBuilder from '../../frontend/node_modules/@axe-core/playwright/dist/index.js';
import type {Page} from '../../frontend/node_modules/@playwright/test/index.js';

async function login(page:Page,email:string){
 const csrf=await(await page.request.get('/api/auth/csrf')).json();
 expect((await page.request.post('/api/auth/login',{data:{email,password:'DemoRecruit!2026'},headers:{[csrf.headerName]:csrf.token}})).status()).toBe(200);
}
async function audit(page:Page,url:string){
 await page.goto(url);await expect(page.locator('main h1')).toBeVisible();await expect(page.locator('.loading')).toHaveCount(0);
 await page.evaluate(async()=>{await document.fonts.ready;await Promise.all(document.getAnimations().filter(a=>a.effect?.getTiming().iterations!==Infinity).map(a=>a.finished.catch(()=>{})));});
 const result=await new AxeBuilder({page}).analyze();
 expect(result.violations.filter(v=>v.impact==='critical'||v.impact==='serious'),url).toEqual([]);
 const tiny=await page.locator('main').evaluate(main=>[...main.querySelectorAll('p,label,input,textarea,select,button,td,a,small')].filter(e=>e.getClientRects().length&&parseFloat(getComputedStyle(e).fontSize)<15).map(e=>e.tagName+':'+e.textContent?.slice(0,40)));
 expect(tiny,url+' text below 15px').toEqual([]);
}

test('authenticated pages have readable accessible controls for both roles',async({page})=>{
 test.setTimeout(150000);
 const jobs=await(await page.request.get('/api/jobs')).json();const j=jobs.find((j:{title:string})=>j.title==='Junior Java Developer');
 await login(page,'emma.wilson@example.com');
 const apps=await(await page.request.get('/api/applications/mine')).json();const ints=await(await page.request.get('/api/interviews')).json();
 for(const url of ['/account','/candidate/profile','/candidate/applications','/applications/'+apps[0].id,'/interviews','/interviews/'+ints[0].id,'/notifications','/jobs/'+j.id])await audit(page,url);
 await login(page,'olivia.bennett@northstar.example');
 const companyApps=await(await page.request.get('/api/company/applications')).json();const app=companyApps.find((a:{status:string})=>a.status==='INTERVIEW');const interviews=await(await page.request.get('/api/interviews')).json();
 for(const url of ['/recruiter/company','/recruiter/jobs','/recruiter/jobs/new','/recruiter/jobs/'+j.id+'/edit','/recruiter/applications','/applications/'+app.id,'/interviews/'+interviews[0].id,'/notifications'])await audit(page,url);
 await login(page,'sophie.turner@example.com');await audit(page,'/recruiter/onboarding');
});

test('keyboard navigation, salary slider, pointer highlight and stale identity recover',async({page})=>{
 await login(page,'olivia.bennett@northstar.example');await page.goto('/recruiter/jobs/new');await expect(page.getByRole('heading',{name:'Create a job opening'})).toBeVisible();
 await page.getByLabel('Include a salary range').check();const slider=page.getByRole('slider',{name:'Quick adjustment — minimum'});await slider.focus();await page.keyboard.press('ArrowRight');await expect(page.getByLabel('Minimum (EUR / month)',{exact:true})).toHaveValue('2050');
 const button=page.getByRole('button',{name:'Save draft',exact:true});await button.hover();expect(await button.evaluate(e=>(e as HTMLElement).style.getPropertyValue('--pointer-x'))).not.toBe('');
 page.once('dialog',d=>d.accept());await page.goto('/jobs');await page.setViewportSize({width:390,height:844});
 await page.getByRole('button',{name:'Toggle navigation'}).focus();await page.keyboard.press('Enter');await expect(page.locator('#main-nav')).toBeVisible();await page.getByRole('link',{name:'Job openings',exact:true}).focus();await page.keyboard.press('Escape');await expect(page.getByRole('button',{name:'Toggle navigation'})).toBeFocused();await expect(page.locator('#main-nav')).not.toBeVisible();
 const token=await(await page.request.get('/api/auth/csrf')).json();await page.request.post('/api/auth/logout',{headers:{[token.headerName]:token.token}});
 await page.getByRole('button',{name:'Toggle navigation'}).click();await page.getByRole('link',{name:'Job openings',exact:true}).click();await expect(page).toHaveURL(/\/login/);await expect(page.getByRole('heading',{name:'Sign in',exact:true})).toBeVisible();
 await page.emulateMedia({reducedMotion:'reduce'});await page.goto('/jobs');expect(await page.locator('.screen-enter').evaluate(e=>getComputedStyle(e).animationName)).toBe('none');
});
