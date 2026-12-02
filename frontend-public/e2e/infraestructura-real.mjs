/** Comprueba Maps en los tres orígenes Docker, sin escribir datos de negocio. */
import { chromium, expect } from '@playwright/test';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
process.chdir(path.resolve(path.dirname(fileURLToPath(import.meta.url)), '../..'));
const cfg = Object.fromEntries(fs.readFileSync(process.env.E2E_ENV_FILE || '.env', 'utf8').split(/\r?\n/)
  .filter(l=>l && !l.startsWith('#') && l.includes('='))
  .map(l=>[l.slice(0,l.indexOf('=')),l.slice(l.indexOf('=')+1)]));
const fixture = JSON.parse(fs.readFileSync('tmp/public-e2e-ids.json','utf8'));
const admin = `http://127.0.0.1:${cfg.FRONTEND_ADMIN_PORT || 8091}`;
const publics = [cfg.FRONTEND_PUBLIC_1_PORT || 8092,cfg.FRONTEND_PUBLIC_2_PORT || 8093].map(p=>`http://127.0.0.1:${p}`);
const browser = await chromium.launch({channel:process.env.E2E_BROWSER_CHANNEL || 'msedge',headless:true});
const results=[];
try {
  for (const [index,url] of publics.entries()) {
    const context=await browser.newContext({viewport:{width:1440,height:1000}});
    const page=await context.newPage();
    const response=await page.goto(url+'/mapa?departamentoId='+fixture.ids.departamento);
    expect(response.headers()['x-aquacontrol-instance']).toBe('frontend-public-'+(index+1));
    await page.locator('[data-map-ready="true"]').waitFor({timeout:35000});
    await expect(page.getByRole('button',{name:fixture.names.cuerpo+' · Sin muestreos',exact:true})).toBeVisible();
    await page.getByRole('button',{name:fixture.names.cuerpo+' · Sin muestreos',exact:true}).click();
    await expect(page.getByRole('link',{name:'Conocer este cuerpo de agua',exact:true})).toHaveAttribute('href','/cuerpos-agua/'+fixture.ids.cuerpo);
    await page.screenshot({path:`tmp/devops-mapa-public-${index+1}.png`,fullPage:true});
    results.push({origin:url,tiles:true,marker:true,instance:index+1});
    await context.close();
  }
  const context=await browser.newContext({viewport:{width:1440,height:1000}});
  const page=await context.newPage();
  await page.goto(admin);
  await page.getByLabel('Correo electrónico',{exact:true}).fill(cfg.BOOTSTRAP_ADMIN_EMAIL);
  await page.getByLabel('Contraseña',{exact:true}).fill(cfg.BOOTSTRAP_ADMIN_PASSWORD);
  await page.getByRole('button',{name:'Iniciar sesión',exact:true}).click();
  await expect(page.getByRole('heading',{name:'Panorama del monitoreo',exact:true})).toBeVisible();
  await page.getByRole('link',{name:'Cuerpos de agua',exact:true}).click();
  await page.getByRole('button',{name:'Registrar cuerpo de agua',exact:true}).click();
  const modal=page.getByRole('dialog');
  await modal.locator('[data-map-ready="true"]').waitFor({timeout:35000});
  const before=await modal.getByLabel('Longitud',{exact:true}).inputValue();
  await modal.locator('.map-wrap').click({position:{x:220,y:140}});
  await expect(modal.getByLabel('Longitud',{exact:true})).not.toHaveValue(before);
  await page.screenshot({path:'tmp/devops-mapa-admin.png',fullPage:true});
  await page.keyboard.press('Escape');
  results.push({origin:admin,tiles:true,coordinateClick:true});
  fs.writeFileSync('tmp/devops-mapas.json',JSON.stringify({success:true,results},null,2));
  console.log('Google Maps real verificado en8091,8092 y8093; tiles, marcadores y selección de coordenadas.');
} catch(e) {
  console.error(String(e.message).replace(/AIza[\w-]+/g,'[OCULTA]'));
  process.exitCode=1;
} finally { await browser.close(); }
