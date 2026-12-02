/** Maps real en ambos dominios HTTPS, sin editar hosts ni guardar formularios. */
import {chromium,expect} from '@playwright/test';
import {proxyBrowserArgs} from './proxy-transport.mjs';
import fs from 'node:fs';
const cfg=Object.fromEntries(fs.readFileSync('.env','utf8').split(/\r?\n/).filter(l=>l&&!l.startsWith('#')&&l.includes('=')).map(l=>[l.slice(0,l.indexOf('=')),l.slice(l.indexOf('=')+1)]));
const fixture=JSON.parse(fs.readFileSync('tmp/public-e2e-ids.json','utf8'));
const port=cfg.REVERSE_PROXY_HTTPS_PORT||'443',suffix=port==='443'?'':':'+port;
process.env.E2E_PROXY_URL='https://127.0.0.1:'+port;
const browser=await chromium.launch({channel:'msedge',headless:true,args:proxyBrowserArgs()});
try {
 const context=await browser.newContext({viewport:{width:1440,height:1000}});const page=await context.newPage();
 const insecure=[];page.on('request',request=>{if(request.url().startsWith('http:'))insecure.push('Solicitud HTTP desde pagina HTTPS');});
 page.on('console',message=>{if(/mixed content/i.test(message.text()))insecure.push('Aviso de contenido mixto');});
 await page.goto('https://aquacontrol.test'+suffix+'/mapa?departamentoId='+fixture.ids.departamento);
 await page.locator('[data-map-ready="true"]').waitFor({timeout:35000});
 await page.screenshot({path:'tmp/nginx-mapa-publico.png',fullPage:true});
 await page.goto('https://admin.aquacontrol.test'+suffix);
 await page.getByLabel('Correo electrónico',{exact:true}).fill(cfg.BOOTSTRAP_ADMIN_EMAIL);
 await page.getByLabel('Contraseña',{exact:true}).fill(cfg.BOOTSTRAP_ADMIN_PASSWORD);
 await page.getByRole('button',{name:'Iniciar sesión',exact:true}).click();
 await expect(page.getByRole('heading',{name:'Panorama del monitoreo',exact:true})).toBeVisible();
 await page.getByRole('link',{name:'Cuerpos de agua',exact:true}).click();
 await page.getByRole('button',{name:'Registrar cuerpo de agua',exact:true}).click();
 const modal=page.getByRole('dialog');await modal.locator('[data-map-ready="true"]').waitFor({timeout:35000});
 const before=await modal.getByLabel('Longitud',{exact:true}).inputValue();
 await modal.locator('.map-wrap').click({position:{x:220,y:140}});
 await expect(modal.getByLabel('Longitud',{exact:true})).not.toHaveValue(before);
 await page.screenshot({path:'tmp/nginx-mapa-admin.png',fullPage:true});
 await page.keyboard.press('Escape');
 expect(insecure).toEqual([]);
 fs.writeFileSync('tmp/nginx-mapas.json',JSON.stringify({success:true,origins:['https://aquacontrol.test'+suffix,'https://admin.aquacontrol.test'+suffix],tiles:true,coordinateClick:true,mixedContent:false},null,2));
 console.log('Google Maps verificado en ambos dominios HTTPS; sin cambios en hosts ni Google Cloud.');
} catch(e){console.error(String(e.message).replace(/AIza[\w-]+/g,'[OCULTA]'));process.exitCode=1;}
finally{await browser.close();}
