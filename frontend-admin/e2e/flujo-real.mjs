/** Prueba de navegador con backend real. Crea demostraciones y las conserva.
 * Ejecutar desde la raíz. E2E_ENV_FILE contiene solo la ruta al .env local.
 * No se registran contraseñas, JWT ni claves de Google Maps.
 */
import { chromium, expect } from "@playwright/test";
import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { fileURLToPath } from "node:url";
process.chdir(
  path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../.."),
);
const base = process.env.E2E_BASE_URL || "http://127.0.0.1:5173";
const envPath = process.env.E2E_ENV_FILE || ".env";
const cfg = Object.fromEntries(
  fs
    .readFileSync(envPath, "utf8")
    .split(/\r?\n/)
    .filter((x) => x.includes("=") && !x.startsWith("#"))
    .map((x) => {
      const i = x.indexOf("=");
      return [x.slice(0, i), x.slice(i + 1).replace(/^['"]|['"]$/g, "")];
    }),
);
if (!cfg.BOOTSTRAP_ADMIN_EMAIL || !cfg.BOOTSTRAP_ADMIN_PASSWORD)
  throw new Error(
    "Configura las credenciales locales de verificación administrativa en el archivo indicado.",
  );
const browser = await chromium.launch({
  channel: process.env.E2E_BROWSER_CHANNEL || "msedge",
  headless: true,
});
const context = await browser.newContext({
  viewport: { width: 1440, height: 1000 },
  acceptDownloads: true,
});
const page = await context.newPage();
const mixedContent=[];
page.on('request',r=>{if(base.startsWith('https:')&&r.url().startsWith('http:'))mixedContent.push('Solicitud HTTP en pagina HTTPS');});
page.on('console',m=>{if(/mixed content/i.test(m.text()))mixedContent.push('Aviso de contenido mixto');});

page.setDefaultTimeout(20000);
const suffix = crypto.randomUUID().slice(0, 8),
  password = crypto.randomBytes(24).toString("base64url") + "Aa1";
const techEmail = `ui-${suffix}@agua.test`,
  techName = "Técnico UI " + suffix,
  apellido = "Monitoreo";
const names = {
  departamento: "UI Santa Cruz " + suffix,
  municipio: "UI Porongo " + suffix,
  comunidad: "UI Comunidad " + suffix,
  cuerpo: "Río de monitoreo UI " + suffix,
  salida: "Monitoreo UI " + suffix,
  titulo: "Análisis del río UI " + suffix,
};
const ids = {},
  events = [],
  errors = [];
const redact = (s) =>
  String(s)
    .replace(/AIza[\w-]+/g, "[CLAVE_OCULTA]")
    .replace(/Bearer [\w.-]+/g, "Bearer [OCULTO]");
page.on("pageerror", (e) => errors.push(redact(e.message)));
page.on("console", (m) => {
  if (m.type() === "error") errors.push(redact(m.text()) + " @ " + (m.location().url ? new URL(m.location().url).pathname : "sin ubicación"));
});
page.on("response", (r) => {
  const u = new URL(r.url());
  if (u.pathname.startsWith("/api/"))
    events.push({
      method: r.request().method(),
      path: u.pathname,
      status: r.status(),
    });
});
fs.mkdirSync("tmp", { recursive: true });
function save() {
  fs.writeFileSync(
    "tmp/frontend-e2e-ids.json",
    JSON.stringify({ ids, names }, null, 2),
  );
}
async function request(method, resource, action) {
  const response = page.waitForResponse(
    (r) =>
      r.request().method() === method &&
      new URL(r.url()).pathname === "/api" + resource,
  );
  await action();
  const r = await response;
  if (r.status() >= 400)
    throw new Error(`${method} ${resource}: HTTP ${r.status()}`);
  const text = await r.text();
  return text ? JSON.parse(text) : null;
}
async function nav(label) {
  if (
    await page
      .getByRole("button", { name: "Abrir menú", exact: true })
      .isVisible()
  )
    await page.getByRole("button", { name: "Abrir menú", exact: true }).click();
  await page.getByRole("link", { name: label, exact: true }).click();
}
async function login(email, pwd) {
  await page.getByLabel("Correo electrónico", { exact: true }).fill(email);
  await page.getByLabel("Contraseña", { exact: true }).fill(pwd);
  await page
    .getByRole("button", { name: "Iniciar sesión", exact: true })
    .click();
  await expect(
    page.getByRole("heading", {
      name:
        email === techEmail
          ? "Mi actividad de campo"
          : "Panorama del monitoreo",
      exact: true,
    }),
  ).toBeVisible();
}
async function logout() {
  await page
    .getByRole("button", { name: "Cerrar sesión", exact: true })
    .click();
  await expect(
    page.getByRole("button", { name: "Iniciar sesión", exact: true }),
  ).toBeVisible();
}
async function selectPlaces(level = "comunidad") {
  const dialog = page.getByRole("dialog");
  await dialog
    .getByLabel("Departamento", { exact: true })
    .selectOption({ label: names.departamento });
  if (level !== "departamento")
    await dialog
      .getByLabel("Municipio", { exact: true })
      .selectOption({ label: names.municipio });
  if (level === "comunidad")
    await dialog
      .getByLabel("Comunidad", { exact: true })
      .selectOption({ label: names.comunidad });
}
async function modalSaved(method, resource, button) {
  const result = await request(method, resource, () =>
    page
      .getByRole("dialog")
      .getByRole("button", { name: button, exact: true })
      .click(),
  );
  await expect(page.getByRole("dialog")).not.toBeVisible();
  return result;
}
try {
  await page.goto(base);
  await login(cfg.BOOTSTRAP_ADMIN_EMAIL, cfg.BOOTSTRAP_ADMIN_PASSWORD);
  await expect(page.locator(".recharts-sector").first()).toBeVisible();
  await page.screenshot({
    animations: "disabled",
    path: "tmp/frontend-dashboard-escritorio.png",
    fullPage: true,
  });
  await nav("Usuarios");
  await page
    .getByRole("button", { name: "Registrar usuario", exact: true })
    .click();
  let modal = page.getByRole("dialog");
  await modal.getByLabel("Nombre", { exact: true }).fill(techName);
  await modal.getByLabel("Apellido", { exact: true }).fill(apellido);
  await modal.getByLabel("Correo electrónico", { exact: true }).fill(techEmail);
  await modal.getByLabel("Contraseña", { exact: true }).fill(password);
  ids.tecnico = (await modalSaved("POST", "/usuarios", "Guardar usuario")).id;
  save();
  await nav("Departamentos");
  await page
    .getByRole("button", { name: "Registrar departamento", exact: true })
    .click();
  await page
    .getByRole("dialog")
    .getByLabel("Nombre", { exact: true })
    .fill(names.departamento);
  ids.departamento = (
    await modalSaved("POST", "/departamentos", "Guardar localidad")
  ).id;
  save();
  await nav("Municipios");
  await page
    .getByRole("button", { name: "Registrar municipio", exact: true })
    .click();
  await selectPlaces("departamento");
  await page
    .getByRole("dialog")
    .getByLabel("Nombre", { exact: true })
    .fill(names.municipio);
  ids.municipio = (
    await modalSaved("POST", "/municipios", "Guardar localidad")
  ).id;
  save();
  await nav("Comunidades");
  await page
    .getByRole("button", { name: "Registrar comunidad", exact: true })
    .click();
  await selectPlaces("municipio");
  await page
    .getByRole("dialog")
    .getByLabel("Nombre", { exact: true })
    .fill(names.comunidad);
  ids.comunidad = (
    await modalSaved("POST", "/comunidades", "Guardar localidad")
  ).id;
  save();
  await nav("Cuerpos de agua");
  await page
    .getByRole("button", { name: "Registrar cuerpo de agua", exact: true })
    .click();
  modal = page.getByRole("dialog");
  await modal.getByLabel("Nombre", { exact: true }).fill(names.cuerpo);
  await modal
    .getByLabel("Descripción", { exact: true })
    .fill(
      "Punto de monitoreo creado para verificar el flujo completo de la interfaz.",
    );
  await selectPlaces();
  await modal.locator('[data-map-ready="true"]').waitFor({ timeout: 30000 });
  const before = await modal
    .getByLabel("Longitud", { exact: true })
    .inputValue();
  await modal.locator(".map-wrap").click({ position: { x: 220, y: 140 } });
  await expect(modal.getByLabel("Longitud", { exact: true })).not.toHaveValue(
    before,
  );
  await modal.getByLabel("Latitud", { exact: true }).fill("-17.75");
  await modal.getByLabel("Longitud", { exact: true }).fill("-63.15");
  await page.screenshot({
    animations: "disabled",
    path: "tmp/frontend-formulario-mapa.png",
    fullPage: true,
  });
  ids.cuerpo = (
    await modalSaved("POST", "/cuerpos-agua", "Guardar cuerpo de agua")
  ).id;
  save();
  await page
    .getByRole("textbox", { name: "Buscar por nombre…", exact: true })
    .fill(names.cuerpo);
  await page
    .getByRole("row")
    .filter({ hasText: names.cuerpo })
    .getByRole("link", { name: "Ver detalle" })
    .click();
  const imageResponse = await request(
    "POST",
    `/cuerpos-agua/${ids.cuerpo}/archivos`,
    () =>
      page
        .getByLabel("Seleccionar archivos", { exact: true })
        .setInputFiles(
          path.resolve("file-service/src/test/resources/media/agua.png"),
        ),
  );
  ids.imagen = imageResponse.id;
  save();
  await expect(page.getByAltText("agua.png")).toBeVisible();
  await request("PATCH", `/cuerpos-agua/${ids.cuerpo}/imagen-principal`, () =>
    page
      .getByRole("button", {
        name: "Seleccionar principal " + ids.imagen,
        exact: true,
      })
      .click(),
  );
  await request(
    "PATCH",
    `/cuerpos-agua/${ids.cuerpo}/archivos/${ids.imagen}/visibilidad-publica`,
    () =>
      page
        .getByRole("button", {
          name: "Hacer público " + ids.imagen,
          exact: true,
        })
        .click(),
  );
  await nav("Salidas de campo");
  await page
    .getByRole("link", { name: "Programar salida", exact: true })
    .click();
  await page.getByLabel("Descripción", { exact: true }).fill(names.salida);
  await page.getByLabel("Fecha de inicio", { exact: true }).fill("2026-12-05");
  await page
    .getByLabel("Fecha de finalización", { exact: true })
    .fill("2026-12-08");
  await page
    .getByRole("checkbox", { name: techName + " " + apellido, exact: true })
    .check();
  await page
    .getByRole("checkbox", {
      name: names.cuerpo + " · #" + ids.cuerpo,
      exact: true,
    })
    .check();
  ids.salida = (
    await request("POST", "/salidas-campo", () =>
      page
        .getByRole("button", { name: "Guardar salida de campo", exact: true })
        .click(),
    )
  ).id;
  save();
  await expect(
    page.getByRole("heading", {
      name: "Salida de campo #" + ids.salida,
      exact: true,
    }),
  ).toBeVisible();
  await logout();
  await login(techEmail, password);
  await expect(
    page.getByRole("link", { name: "Usuarios", exact: true }),
  ).toHaveCount(0);
  await page.evaluate(() => {
    window.history.pushState({}, "", "/usuarios");
    window.dispatchEvent(new PopStateEvent("popstate"));
  });
  await expect(
    page.getByRole("heading", { name: "Acceso no autorizado", exact: true }),
  ).toBeVisible();
  await nav("Mis salidas de campo");
  await page
    .getByRole("row")
    .filter({ hasText: names.salida })
    .getByRole("link", { name: "Ver detalle" })
    .click();
  await expect(
    page.getByRole("heading", {
      name: "Salida de campo #" + ids.salida,
      exact: true,
    }),
  ).toBeVisible();
  await page
    .locator("main")
    .getByRole("link", { name: "Registrar muestreo", exact: true })
    .click();
  await expect(page.getByLabel("Salida de campo", { exact: true })).toHaveValue(
    String(ids.salida),
  );
  await page
    .getByLabel("Cuerpo de agua", { exact: true })
    .selectOption(String(ids.cuerpo));
  await page
    .getByLabel("Fecha y hora del muestreo (UTC)", { exact: true })
    .fill("2026-12-05T10:30");
  await page
    .getByLabel("Observaciones de campo", { exact: true })
    .fill("Medición UI con evidencia. No certifica potabilidad.");
  await page.getByLabel("Turbidez (NTU)", { exact: true }).fill("12.5");
  await page.getByLabel("Ancho (m)", { exact: true }).fill("5");
  await page.getByLabel("Profundidad media (m)", { exact: true }).fill("1.5");
  await page.getByLabel("Velocidad media (m/s)", { exact: true }).fill("0.8");
  await expect(page.locator(".measurement-preview.highlight")).toContainText(
    "6",
  );
  await expect.poll(()=>page.evaluate(()=>{
    const main=document.querySelector('.main-shell').getBoundingClientRect();
    const sidebar=document.querySelector('.sidebar').getBoundingClientRect();
    return main.x>=sidebar.right-1 && document.documentElement.scrollWidth<=innerWidth;
  })).toBe(true);
  await page.screenshot({
    animations: "disabled",
    path: "tmp/frontend-formulario-muestreo.png",
    fullPage: true,
  });
  ids.muestreo = (
    await request("POST", "/tecnico/muestreos", () =>
      page
        .getByRole("button", { name: "Guardar borrador", exact: true })
        .click(),
    )
  ).id;
  save();
  await expect(
    page.getByRole("heading", {
      name: "Muestreo #" + ids.muestreo,
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.locator(".result-hero")).toContainText("6");
  ids.evidencia = (
    await request("POST", `/tecnico/muestreos/${ids.muestreo}/archivos`, () =>
      page
        .getByLabel("Seleccionar archivos", { exact: true })
        .setInputFiles(
          path.resolve("file-service/src/test/resources/media/agua.png"),
        ),
    )
  ).id;
  save();
  await expect(page.getByAltText("agua.png")).toBeVisible();
  ids.video = (
    await request("POST", `/tecnico/muestreos/${ids.muestreo}/archivos`, () =>
      page
        .getByLabel("Seleccionar archivos", { exact: true })
        .setInputFiles(
          path.resolve("file-service/src/test/resources/media/agua.webm"),
        ),
    )
  ).id;
  save();
  await page
    .getByRole("button", { name: "Cargar video protegido", exact: true })
    .click();
  await expect(page.locator("video")).toHaveJSProperty("readyState", 4);
  await page
    .getByRole("button", { name: "Enviar a revisión", exact: true })
    .click();
  await request(
    "PATCH",
    `/tecnico/muestreos/${ids.muestreo}/enviar-revision`,
    () => page.getByRole("button", { name: "Confirmar", exact: true }).click(),
  );
  await expect(
    page.getByRole("link", { name: "Editar registro", exact: true }),
  ).toHaveCount(0);
  await logout();
  await login(cfg.BOOTSTRAP_ADMIN_EMAIL, cfg.BOOTSTRAP_ADMIN_PASSWORD);
  await nav("Muestreos");
  await page
    .getByLabel("Cuerpo de agua", { exact: true })
    .selectOption(String(ids.cuerpo));
  await page
    .getByRole("row")
    .filter({ hasText: "#" + ids.muestreo })
    .getByRole("link", { name: "Ver detalle" })
    .click();
  await page.getByRole("button", { name: "Observar", exact: true }).click();
  await page
    .getByLabel("Motivo de la observación", { exact: true })
    .fill("Confirma la lectura NTU y conserva la evidencia.");
  await request("PATCH", `/muestreos/${ids.muestreo}/observar`, () =>
    page
      .getByRole("button", { name: "Registrar observación", exact: true })
      .click(),
  );
  await logout();
  await login(techEmail, password);
  await nav("Mis muestreos");
  await page
    .getByRole("row")
    .filter({ hasText: "#" + ids.muestreo })
    .getByRole("link", { name: "Ver detalle" })
    .click();
  await expect(
    page.getByText("Confirma la lectura NTU y conserva la evidencia.", {
      exact: true,
    }),
  ).toBeVisible();
  await page
    .getByRole("link", { name: "Editar registro", exact: true })
    .click();
  await page.getByLabel("Turbidez (NTU)", { exact: true }).fill("50.1");
  await request("PUT", `/tecnico/muestreos/${ids.muestreo}`, () =>
    page
      .getByRole("button", { name: "Guardar y enviar a revisión", exact: true })
      .click(),
  );
  await expect(
    page.getByRole("heading", {
      name: "Muestreo #" + ids.muestreo,
      exact: true,
    }),
  ).toBeVisible();
  await expect(page.locator(".badge-pendiente_revision")).toBeVisible();
  await logout();
  await login(cfg.BOOTSTRAP_ADMIN_EMAIL, cfg.BOOTSTRAP_ADMIN_PASSWORD);
  await nav("Muestreos");
  await page
    .getByLabel("Cuerpo de agua", { exact: true })
    .selectOption(String(ids.cuerpo));
  await page
    .getByRole("row")
    .filter({ hasText: "#" + ids.muestreo })
    .getByRole("link", { name: "Ver detalle" })
    .click();
  await page
    .getByRole("button", { name: "Aprobar muestreo", exact: true })
    .click();
  await request("PATCH", `/muestreos/${ids.muestreo}/aprobar`, () =>
    page.getByRole("button", { name: "Confirmar", exact: true }).click(),
  );
  await expect(page.locator(".badge-aprobado")).toBeVisible();
  await nav("Publicaciones");
  await page
    .getByRole("button", { name: "Publicar análisis", exact: true })
    .click();
  modal = page.getByRole("dialog");
  await modal
    .getByLabel("Muestreo aprobado", { exact: true })
    .selectOption(String(ids.muestreo));
  await modal.getByLabel("Título", { exact: true }).fill(names.titulo);
  await modal
    .getByLabel("Artículo informativo (opcional)", { exact: true })
    .fill(
      "Se midieron turbidez y caudal. La turbidez por sí sola no certifica la potabilidad del agua.",
    );
  ids.publicacion = (
    await modalSaved("POST", "/publicaciones", "Publicar análisis")
  ).id;
  save();
  const publicResult = await context.request.get(
    base + "/api/public/publicaciones/" + ids.publicacion,
  );
  expect(publicResult.status()).toBe(200);
  expect((await publicResult.json()).turbidez.clasificacion).toBe("MUY_TURBIA");
  await nav("Reportes");
  await page
    .getByLabel("Departamento", { exact: true })
    .selectOption(String(ids.departamento));
  await page
    .getByLabel("Municipio", { exact: true })
    .selectOption(String(ids.municipio));
  await page
    .getByLabel("Comunidad", { exact: true })
    .selectOption(String(ids.comunidad));
  await page
    .getByLabel("Cuerpo de agua", { exact: true })
    .selectOption(String(ids.cuerpo));
  await expect(
    page.getByText("1 resultados filtrados", { exact: true }),
  ).toBeVisible();
  for (const type of [
    "Por cuerpo de agua",
    "Turbidez",
    "Caudal",
    "Salidas de campo",
    "Por técnico",
    "Por comunidad",
  ]) {
    await page.getByRole("button", { name: type, exact: true }).click();
    await expect(page.locator("table tbody tr").first()).toBeVisible();
  }
  const download = page.waitForEvent("download");
  await page
    .getByRole("button", { name: "Exportar 1 registros a CSV", exact: true })
    .click();
  await (await download).saveAs("tmp/frontend-reporte.csv");
  expect(fs.readFileSync("tmp/frontend-reporte.csv", "utf8")).toContain(
    names.comunidad,
  );
  await expect(page.locator(".toast")).toHaveCount(0, { timeout: 8000 });
  await page.setViewportSize({ width: 390, height: 844 });
  await expect
    .poll(() =>
      page.evaluate(
        () => document.documentElement.scrollWidth <= window.innerWidth,
      ),
    )
    .toBe(true);
  await page.screenshot({
    animations: "disabled",
    path: "tmp/frontend-reportes-movil.png",
    fullPage: true,
  });
  await nav("Vista general");
  await expect(
    page.getByRole("heading", { name: "Panorama del monitoreo", exact: true }),
  ).toBeVisible();
  await page.screenshot({
    animations: "disabled",
    path: "tmp/frontend-dashboard-movil.png",
    fullPage: true,
  });
  await expect
    .poll(() =>
      page.evaluate(
        () => document.documentElement.scrollWidth <= window.innerWidth,
      ),
    )
    .toBe(true);
  await page.keyboard.press("Tab");
  expect(await page.evaluate(() => document.activeElement?.tagName)).not.toBe(
    "BODY",
  );
  await nav("Publicaciones");
  await page
    .getByLabel("Cuerpo de agua", { exact: true })
    .selectOption(String(ids.cuerpo));
  await page
    .getByRole("button", {
      name: "Retirar publicación " + ids.publicacion,
      exact: true,
    })
    .click();
  await request("PATCH", `/publicaciones/${ids.publicacion}/retirar`, () =>
    page.getByRole("button", { name: "Confirmar", exact: true }).click(),
  );
  expect(
    (
      await context.request.get(
        base + "/api/public/publicaciones/" + ids.publicacion,
      )
    ).status(),
  ).toBe(404);
  await page.setViewportSize({ width: 1440, height: 1000 });
  await nav("Salidas de campo");
  await page
    .getByRole("textbox", { name: "Buscar en descripciones…", exact: true })
    .fill(names.salida);
  await page
    .getByRole("row")
    .filter({ hasText: names.salida })
    .getByRole("link", { name: "Ver detalle" })
    .click();
  await expect(
    page.getByRole("button", { name: "Editar", exact: true }),
  ).toBeDisabled();
  await expect(
    page.getByRole("button", { name: "Eliminar", exact: true }),
  ).toBeDisabled();
  for (const [label, state] of [
    ["Iniciar salida", "EN_PROGRESO"],
    ["Finalizar salida", "FINALIZADA"],
  ]) {
    await page.getByRole("button", { name: label, exact: true }).click();
    await request("PATCH", `/salidas-campo/${ids.salida}/estado`, () =>
      page.getByRole("button", { name: "Confirmar", exact: true }).click(),
    );
    await expect(page.locator(".badge-" + state.toLowerCase())).toBeVisible();
  }
  await nav("Cuerpos de agua");
  await page
    .getByRole("textbox", { name: "Buscar por nombre…", exact: true })
    .fill(names.cuerpo);
  await page
    .getByRole("row")
    .filter({ hasText: names.cuerpo })
    .getByRole("link", { name: "Ver detalle" })
    .click();
  await request(
    "PATCH",
    `/cuerpos-agua/${ids.cuerpo}/archivos/${ids.imagen}/visibilidad-publica`,
    () =>
      page
        .getByRole("button", {
          name: "Ocultar del público " + ids.imagen,
          exact: true,
        })
        .click(),
  );
  expect(
    (
      await context.request.get(
        base +
          `/api/public/cuerpos-agua/${ids.cuerpo}/archivos/${ids.imagen}/contenido`,
      )
    ).status(),
  ).toBe(404);
  await nav("Usuarios");
  await page
    .getByRole("textbox", { name: "Buscar por nombre o correo…", exact: true })
    .fill(techEmail);
  await page
    .getByRole("button", {
      name: "Desactivar usuario " + ids.tecnico,
      exact: true,
    })
    .click();
  await request("PATCH", `/usuarios/${ids.tecnico}/estado`, () =>
    page.getByRole("button", { name: "Confirmar", exact: true }).click(),
  );
  await expect(page.locator(".badge-inactivo")).toBeVisible();
  expect(errors).toEqual([]);
  expect(mixedContent).toEqual([]);
  fs.writeFileSync(
    "tmp/frontend-e2e-resultados.json",
    JSON.stringify(
      {
        success: true,
        https: base.startsWith("https:"),
        mixedContent,
        ids,
        names,
        requests: events,
        errors,
        googleMaps: "tiles cargados y selección real de coordenadas verificada",
        viewports: ["1440x1000", "390x844"],
        publicacionFinal: "RETIRADA",
        salidaFinal: "FINALIZADA",
        tecnicoFinal: "INACTIVO",
      },
      null,
      2,
    ),
  );
  console.log(
    "Flujo UI real verificado:",
    events.length,
    "respuestas REST, mapas, revisión, publicación, CSV y responsive. IDs:",
    JSON.stringify(ids),
  );
} catch (error) {
  await page
    .screenshot({
    animations: "disabled", path: "tmp/frontend-e2e-error.png", fullPage: true })
    .catch(() => {});
  fs.writeFileSync(
    "tmp/frontend-e2e-resultados.json",
    JSON.stringify(
      {
        success: false,
        ids,
        names,
        requests: events,
        errors,
        url: page.url(),
        selects: await page.locator("select").evaluateAll((els) =>
          els.map((e) => ({
            name: e.name,
            value: e.value,
            disabled: e.disabled,
            options: Array.from(e.options).map((o) => ({
              value: o.value,
              text: o.text,
            })),
          })),
        ),
        error: redact(error.message),
      },
      null,
      2,
    ),
  );
  console.error(redact(error.message));
  process.exitCode = 1;
} finally {
  await browser.close();
}
