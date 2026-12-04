import { defineConfig } from '@playwright/test';
export default defineConfig({testDir:'../tests/e2e',timeout:60000,workers:1,use:{baseURL:process.env['APP_URL']??'http://127.0.0.1:4300',viewport:{width:1440,height:1000},trace:'retain-on-failure'},reporter:[['list'],['json',{outputFile:'../evidence/browser-results.json'}]],outputDir:'test-results'});
