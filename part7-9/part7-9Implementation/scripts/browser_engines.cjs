const {firefox,webkit}=require('../frontend/node_modules/@playwright/test');
const fs=require('node:fs');const path=require('node:path');
(async()=>{const results=[];for(const [name,type] of Object.entries({firefox,webkit})){
 const browser=await type.launch();const page=await browser.newPage({viewport:{width:1440,height:1000}});const errors=[];page.on('pageerror',e=>errors.push(e.message));
 for(const width of [1440,390]){await page.setViewportSize({width,height:1000});for(const route of ['/jobs','/login','/register']){await page.goto((process.env.APP_URL||'http://127.0.0.1:4301')+route);await page.locator('main h1').waitFor();await page.locator('.loading').waitFor({state:'hidden'});if(!(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth+1)))throw new Error(name+' overflow '+route+' '+width);}}
 if(errors.length)throw new Error(errors.join(';'));results.push({engine:name,publicRoutes:3,widths:[1440,390],pageErrors:errors,status:'passed'});await browser.close();}
 fs.writeFileSync(path.join(__dirname,'../evidence/browser-engines.json'),JSON.stringify(results,null,2));console.log(JSON.stringify(results,null,2));})().catch(e=>{console.error(e);process.exit(1)});
