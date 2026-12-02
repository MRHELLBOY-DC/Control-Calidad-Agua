import { chromium } from '@playwright/test';
import { proxyBrowserArgs } from './proxy-transport.mjs';
import fs from 'node:fs';
process.env.E2E_PROXY_URL='https://127.0.0.1';
const browser=await chromium.launch({channel:'msedge',headless:true,args:proxyBrowserArgs()});
try {
 const page=await browser.newPage();const results=[];
 for(const origin of ['https://aquacontrol.test','https://admin.aquacontrol.test']){
  try {await page.goto(origin);results.push({origin,trusted:true});}
  catch(e){results.push({origin,trusted:false,error:String(e.message).split('\n')[0].replace(/AIza[\w-]+/g,'[OCULTA]')});}
 }
 fs.writeFileSync('tmp/tls-browser-confianza.json',JSON.stringify({results,pending:results.some(r=>!r.trusted)},null,2));
 if(results.some(r=>!r.trusted)){console.log('PENDIENTE: instalar CA en Windows con autorizacion; navegador estricto rechazo la CA no confiada.');process.exitCode=2;}
 else console.log('Ambos origenes HTTPS aceptados por el navegador sin excepciones TLS.');
} finally {await browser.close();}
