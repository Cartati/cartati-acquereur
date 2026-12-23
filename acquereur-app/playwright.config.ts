import {defineConfig} from '@playwright/test';
export default defineConfig({
  testDir:'./e2e',workers:1,retries:0,timeout:30000,
  use:{baseURL:'http://127.0.0.1:4310',channel:process.env['CI']?undefined:'chrome',
    trace:'off',screenshot:'off',video:'off',viewport:{width:1440,height:900}},
  webServer:{command:'node e2e/serve.mjs',url:'http://127.0.0.1:4310',reuseExistingServer:false}
});
