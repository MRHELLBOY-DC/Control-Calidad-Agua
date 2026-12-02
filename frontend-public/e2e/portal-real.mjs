/** Prueba integral pública con backend real. Crea y conserva demostraciones.
 * Variables E2E_ENV_FILE, E2E_PUBLIC_URL, E2E_ADMIN_URL. No imprime credenciales.
 */
import { chromium, expect } from "@playwright/test";
import {proxyBrowserArgs,configureProxyTransport} from "./proxy-transport.mjs";
import fs from "node:fs";
import path from "node:path";
import crypto from "node:crypto";
import { fileURLToPath } from "node:url";
process.chdir(
  path.resolve(path.dirname(fileURLToPath(import.meta.url)), "../.."),
);
const base = process.env.E2E_PUBLIC_URL || "http://127.0.0.1:5174",
  adminBase = process.env.E2E_ADMIN_URL || "http://127.0.0.1:5173";
const cfg = Object.fromEntries(
  fs
    .readFileSync(process.env.E2E_ENV_FILE || ".env", "utf8")
    .split(/\r?\n/)
    .filter((l) => l.includes("=") && !l.startsWith("#"))
    .map((l) => {
      const i = l.indexOf("=");
      return [l.slice(0, i), l.slice(i + 1).replace(/^['"]|['"]$/g, "")];
    }),
);
if (!cfg.BOOTSTRAP_ADMIN_EMAIL || !cfg.BOOTSTRAP_ADMIN_PASSWORD)
  throw new Error(
    "Configura las credenciales administrativas locales de verificación.",
  );
const browser = await chromium.launch({
  channel: process.env.E2E_BROWSER_CHANNEL || "msedge",
  headless: true,
  args: proxyBrowserArgs(),
});
const adminContext = await browser.newContext({
    viewport: { width: 1440, height: 1000 },
  }),
  visitorContext = await browser.newContext({
    viewport: { width: 1440, height: 1000 },
  });
configureProxyTransport(adminContext);
configureProxyTransport(visitorContext);
const a = await adminContext.newPage(),
  p = await visitorContext.newPage();
const mixedContent=[];
for(const page of [a,p]){
  page.on('request',r=>{if(base.startsWith('https:')&&r.url().startsWith('http:'))mixedContent.push('Solicitud HTTP en pagina HTTPS');});
  page.on('console',m=>{if(/mixed content/i.test(m.text()))mixedContent.push('Aviso de contenido mixto');});
}
a.setDefaultTimeout(20000);
p.setDefaultTimeout(20000);
const suffix = crypto.randomUUID().slice(0, 8),
  password = crypto.randomBytes(24).toString("base64url") + "Aa1",
  email = "portal-" + suffix + "@agua.test";
const names = {
  departamento: "Portal D " + suffix,
  municipio: "Portal M " + suffix,
  comunidad: "Portal C " + suffix,
  cuerpo: "Río del portal " + suffix,
  titulo: "Monitoreo público " + suffix,
};
const ids = {},
  events = [],
  errors = [],
  security = [];
let adminToken, techToken;
const publications = [];
const allowed404 = new Set();
const redact = (s) =>
  String(s)
    .replace(/AIza[\w-]+/g, "[OCULTA]")
    .replace(/Bearer [\w.-]+/g, "Bearer [OCULTO]");
fs.mkdirSync("tmp", { recursive: true });
const save = () =>
  fs.writeFileSync(
    "tmp/public-e2e-ids.json",
    JSON.stringify({ ids, names }, null, 2),
  );
p.on("pageerror", (e) => errors.push(redact(e.message)));
p.on("console", (m) => {
  if (m.type() === "error") {
    let location = "";
    try {
      location = new URL(m.location().url).pathname;
    } catch {
      /* Sin URL de recurso */
    }
    if (!allowed404.has(location))
      errors.push(redact(m.text()) + " @ " + location);
  }
});
p.on("request", (r) => {
  const u = new URL(r.url());
  if (u.pathname.startsWith("/api/")) {
    if (
      !u.pathname.startsWith("/api/public/") ||
      r.method() !== "GET" ||
      r.headers().authorization ||
      r.headers()["x-service-key"]
    )
      security.push({ method: r.method(), path: u.pathname });
  }
});
p.on("response", (r) => {
  const u = new URL(r.url());
  if (u.pathname.startsWith("/api/public/"))
    events.push({
      method: r.request().method(),
      path: u.pathname,
      status: r.status(),
      range: r.request().headers().range || null,
    });
});
async function api(method, route, data, token = adminToken) {
  const response = await adminContext.request.fetch(
    adminBase + "/api" + route,
    {
      method,
      data,
      headers: token ? { Authorization: "Bearer " + token } : {},
    },
  );
  if (response.status() >= 400)
    throw new Error(`${method} ${route}: HTTP ${response.status()}`);
  return response.status() === 204 ? null : await response.json();
}
async function upload(route, ext, token = adminToken) {
  const mime = { png: "image/png", mp4: "video/mp4", webm: "video/webm" }[ext];
  const response = await adminContext.request.post(adminBase + "/api" + route, {
    headers: { Authorization: "Bearer " + token },
    multipart: {
      file: {
        name: "agua." + ext,
        mimeType: mime,
        buffer: fs.readFileSync(
          "file-service/src/test/resources/media/agua." + ext,
        ),
      },
    },
  });
  expect(response.status()).toBe(201);
  return response.json();
}
async function request(method, route, action) {
  const waiting = a.waitForResponse(
    (r) =>
      r.request().method() === method &&
      new URL(r.url()).pathname === "/api" + route,
  );
  await action();
  const r = await waiting;
  if (r.status() >= 400)
    throw new Error(`${method} ${route}: HTTP ${r.status()}`);
  return r.status() === 204 ? null : await r.json();
}
async function login(email, pwd) {
  await a.getByLabel("Correo electrónico", { exact: true }).fill(email);
  await a.getByLabel("Contraseña", { exact: true }).fill(pwd);
  await a.getByRole("button", { name: "Iniciar sesión", exact: true }).click();
  await expect(
    a.getByRole("heading", {
      name:
        email === cfg.BOOTSTRAP_ADMIN_EMAIL
          ? "Panorama del monitoreo"
          : "Mi actividad de campo",
      exact: true,
    }),
  ).toBeVisible();
}
async function logout() {
  await a.getByRole("button", { name: "Cerrar sesión", exact: true }).click();
  await expect(
    a.getByRole("button", { name: "Iniciar sesión", exact: true }),
  ).toBeVisible();
}
async function nav(label) {
  const button = p.getByRole("button", {
    name: "Abrir navegación",
    exact: true,
  });
  if (await button.isVisible()) {
    await button.click();
    await p
      .getByRole("dialog", { name: "Navegación pública" })
      .getByRole("link", { name: label, exact: true })
      .click();
  } else
    await p
      .getByRole("navigation", { name: "Navegación principal" })
      .getByRole("link", { name: label, exact: true })
      .click();
}
async function filterPlaces() {
  await p
    .getByLabel("Departamento", { exact: true })
    .selectOption(String(ids.departamento));
  await p
    .getByLabel("Municipio", { exact: true })
    .selectOption(String(ids.municipio));
  await p
    .getByLabel("Comunidad", { exact: true })
    .selectOption(String(ids.comunidad));
}
try {
  adminToken = (
    await api(
      "POST",
      "/auth/login",
      {
        email: cfg.BOOTSTRAP_ADMIN_EMAIL,
        password: cfg.BOOTSTRAP_ADMIN_PASSWORD,
      },
      null,
    )
  ).accessToken;
  ids.tecnico = (
    await api("POST", "/usuarios", {
      nombre: "Técnico Portal " + suffix,
      apellido: "Verificación",
      email,
      password,
      rol: "TECNICO",
    })
  ).id;
  save();
  techToken = (await api("POST", "/auth/login", { email, password }, null))
    .accessToken;
  ids.departamento = (
    await api("POST", "/departamentos", { nombre: names.departamento })
  ).id;
  ids.municipio = (
    await api("POST", "/municipios", {
      nombre: names.municipio,
      departamentoId: ids.departamento,
    })
  ).id;
  ids.comunidad = (
    await api("POST", "/comunidades", {
      nombre: names.comunidad,
      municipioId: ids.municipio,
    })
  ).id;
  save();
  await a.goto(adminBase);
  await login(cfg.BOOTSTRAP_ADMIN_EMAIL, cfg.BOOTSTRAP_ADMIN_PASSWORD);
  await a.getByRole("link", { name: "Cuerpos de agua", exact: true }).click();
  await a
    .getByRole("button", { name: "Registrar cuerpo de agua", exact: true })
    .click();
  const modal = a.getByRole("dialog");
  await modal.getByLabel("Nombre", { exact: true }).fill(names.cuerpo);
  await modal
    .getByLabel("Descripción", { exact: true })
    .fill(
      "Registro de verificación del portal público. Mediciones de demostración.",
    );
  await modal
    .getByLabel("Departamento", { exact: true })
    .selectOption(String(ids.departamento));
  await modal
    .getByLabel("Municipio", { exact: true })
    .selectOption(String(ids.municipio));
  await modal
    .getByLabel("Comunidad", { exact: true })
    .selectOption(String(ids.comunidad));
  ids.cuerpo = (
    await request("POST", "/cuerpos-agua", () =>
      modal
        .getByRole("button", { name: "Guardar cuerpo de agua", exact: true })
        .click(),
    )
  ).id;
  save();
  await expect(modal).not.toBeVisible();
  ids.imagen = (await upload(`/cuerpos-agua/${ids.cuerpo}/archivos`, "png")).id;
  ids.video = (await upload(`/cuerpos-agua/${ids.cuerpo}/archivos`, "webm")).id;
  ids.imagenPrivada = (
    await upload(`/cuerpos-agua/${ids.cuerpo}/archivos`, "png")
  ).id;
  save();
  await api("PATCH", `/cuerpos-agua/${ids.cuerpo}/imagen-principal`, {
    archivoId: ids.imagen,
  });
  for (const file of [ids.imagen, ids.video])
    await api(
      "PATCH",
      `/cuerpos-agua/${ids.cuerpo}/archivos/${file}/visibilidad-publica`,
      { publico: true },
    );
  ids.salida = (
    await api("POST", "/salidas-campo", {
      descripcion: "Salida Portal " + suffix,
      fechaInicio: "2026-12-05",
      fechaFin: "2026-12-08",
      tecnicosIds: [ids.tecnico],
      cuerposAguaIds: [ids.cuerpo],
    })
  ).id;
  save();
  await logout();
  await login(email, password);
  await a
    .getByRole("complementary", { name: "Navegación principal" })
    .getByRole("link", { name: "Registrar muestreo", exact: true })
    .click();
  await a
    .getByLabel("Salida de campo", { exact: true })
    .selectOption(String(ids.salida));
  await a
    .getByLabel("Cuerpo de agua", { exact: true })
    .selectOption(String(ids.cuerpo));
  await a
    .getByLabel("Fecha y hora del muestreo (UTC)", { exact: true })
    .fill("2026-12-07T10:30");
  await a
    .getByLabel("Observaciones de campo", { exact: true })
    .fill("OBSERVACIÓN PRIVADA " + suffix);
  for (const [label, value] of [
    ["Turbidez (NTU)", "12.5"],
    ["Ancho (m)", "5"],
    ["Profundidad media (m)", "1.5"],
    ["Velocidad media (m/s)", "0.8"],
  ])
    await a.getByLabel(label, { exact: true }).fill(value);
  ids.muestreo = (
    await request("POST", "/tecnico/muestreos", () =>
      a.getByRole("button", { name: "Guardar borrador", exact: true }).click(),
    )
  ).id;
  save();
  await expect(
    a.getByRole("heading", { name: "Muestreo #" + ids.muestreo, exact: true }),
  ).toBeVisible();
  ids.evidencia = (
    await request("POST", `/tecnico/muestreos/${ids.muestreo}/archivos`, () =>
      a
        .getByLabel("Seleccionar archivos", { exact: true })
        .setInputFiles(
          path.resolve("file-service/src/test/resources/media/agua.png"),
        ),
    )
  ).id;
  save();
  await expect(a.getByAltText("agua.png")).toBeVisible();
  ids.videoEvidencia = (
    await upload(
      `/tecnico/muestreos/${ids.muestreo}/archivos`,
      "mp4",
      techToken,
    )
  ).id;
  save();
  await a
    .getByRole("button", { name: "Enviar a revisión", exact: true })
    .click();
  await request(
    "PATCH",
    `/tecnico/muestreos/${ids.muestreo}/enviar-revision`,
    () => a.getByRole("button", { name: "Confirmar", exact: true }).click(),
  );
  const sample = (day, ntu, speed) => ({
    salidaCampoId: ids.salida,
    cuerpoAguaId: ids.cuerpo,
    fechaMuestreo: `2026-12-${day}T10:30:00`,
    observaciones: "REGISTRO PRIVADO " + suffix,
    turbidez: { ntu },
    caudal: { ancho: 5, profundidadMedia: 1.5, velocidadMedia: speed },
  });
  ids.anterior = (
    await api("POST", "/tecnico/muestreos", sample("05", 0, 0), techToken)
  ).id;
  ids.privado = (
    await api("POST", "/tecnico/muestreos", sample("08", 999, 1), techToken)
  ).id;
  save();
  for (const id of [ids.anterior, ids.privado]) {
    await api(
      "PATCH",
      `/tecnico/muestreos/${id}/enviar-revision`,
      undefined,
      techToken,
    );
    await api("PATCH", `/muestreos/${id}/aprobar`);
  }
  await logout();
  await login(cfg.BOOTSTRAP_ADMIN_EMAIL, cfg.BOOTSTRAP_ADMIN_PASSWORD);
  await a.getByRole("link", { name: "Muestreos", exact: true }).click();
  await a
    .getByLabel("Cuerpo de agua", { exact: true })
    .selectOption(String(ids.cuerpo));
  await a
    .getByRole("row")
    .filter({ hasText: "#" + ids.muestreo })
    .getByRole("link", { name: "Ver detalle" })
    .click();
  await a
    .getByRole("button", { name: "Aprobar muestreo", exact: true })
    .click();
  await request("PATCH", `/muestreos/${ids.muestreo}/aprobar`, () =>
    a.getByRole("button", { name: "Confirmar", exact: true }).click(),
  );
  await expect(a.locator(".badge-aprobado")).toBeVisible();
  await a.getByRole("link", { name: "Publicaciones", exact: true }).click();
  await a
    .getByRole("button", { name: "Publicar análisis", exact: true })
    .click();
  const publish = a.getByRole("dialog");
  await publish
    .getByLabel("Muestreo aprobado", { exact: true })
    .selectOption(String(ids.muestreo));
  await publish.getByLabel("Título", { exact: true }).fill(names.titulo);
  await publish
    .getByLabel("Artículo informativo (opcional)", { exact: true })
    .fill(
      "Turbidez y caudal revisados para el portal. La información no certifica potabilidad.",
    );
  ids.publicacion = (
    await request("POST", "/publicaciones", () =>
      publish
        .getByRole("button", { name: "Publicar análisis", exact: true })
        .click(),
    )
  ).id;
  publications.push(ids.publicacion);
  save();
  await expect(publish).not.toBeVisible();
  ids.publicacionAnterior = (
    await api("POST", "/publicaciones", {
      muestreoId: ids.anterior,
      titulo: "Análisis anterior " + suffix,
      articulo: null,
    })
  ).id;
  publications.push(ids.publicacionAnterior);
  save();
  await p.goto(base);
  await expect(
    p.getByRole("heading", {
      name: "Conoce el estado de nuestros cuerpos de agua.",
      exact: true,
    }),
  ).toBeVisible();
  await expect(p.locator(".statistics-card").last()).toBeVisible();
  expect(
    await p
      .getByRole("button", { name: "Iniciar sesión", exact: true })
      .count(),
  ).toBe(0);
  await p.screenshot({
    animations: "disabled", path: "tmp/public-home-real.png", fullPage: true });
  await nav("Cuerpos de agua");
  await expect(
    p.getByRole("button", { name: "Página siguiente" }),
  ).toBeEnabled();
  await p.getByRole("button", { name: "Página siguiente" }).click();
  await expect(p).toHaveURL(/page=1/);
  await filterPlaces();
  await p.getByRole("searchbox").fill(names.cuerpo);
  await expect(
    p.getByText("1 cuerpos de agua encontrados", { exact: true }),
  ).toBeVisible();
  await expect(p).toHaveURL(/comunidadId=/);
  await p.reload();
  await expect(
    p.getByRole("heading", { name: names.cuerpo, exact: true }),
  ).toBeVisible();
  await p
    .getByRole("link", { name: "Ver detalles de " + names.cuerpo, exact: true })
    .click();
  await expect(
    p.getByRole("heading", { name: names.cuerpo, exact: true }),
  ).toBeVisible();
  await expect(p.locator(".body-heading .water-badge")).toHaveText("Turbia");
  await expect(p.locator(".result-card").first()).toContainText("12,5");
  await expect(p.locator(".flow-result")).toContainText("6");
  expect(await p.locator(".plain-text").allTextContents()).not.toContain(
    "OBSERVACIÓN PRIVADA " + suffix,
  );
  await p
    .getByRole("tab", { name: "Historial de análisis", exact: true })
    .click();
  await expect(p.getByRole("table")).toBeVisible();
  await expect(p.getByRole("table").getByRole("row")).toHaveCount(3);
  await expect(p.locator(".recharts-line-curve")).toHaveCount(2);
  const dates = await p
    .getByRole("table")
    .locator("tbody tr td:first-child")
    .allTextContents();
  expect(dates[0]).toContain("5");
  expect(dates[1]).toContain("7");
  await p.screenshot({
    animations: "disabled", path: "tmp/public-historial-real.png", fullPage: true });
  await p.getByRole("tab", { name: "Galería multimedia", exact: true }).click();
  await expect(
    p.getByRole("heading", { name: "Galería del cuerpo de agua", exact: true }),
  ).toBeVisible();
  const photo = p
    .getByRole("button", { name: "Ampliar agua.png", exact: true })
    .first();
  await photo.click();
  await expect(p.getByRole("dialog")).toBeVisible();
  await p.keyboard.press("Escape");
  await expect(p.getByRole("dialog")).not.toBeVisible();
  expect(
    events.some(
      (e) =>
        e.path ===
        `/api/public/cuerpos-agua/${ids.cuerpo}/archivos/${ids.video}/contenido`,
    ),
  ).toBe(false);
  const range = p.waitForResponse(
    (r) =>
      new URL(r.url()).pathname ===
        `/api/public/cuerpos-agua/${ids.cuerpo}/archivos/${ids.video}/contenido` &&
      r.status() === 206,
  );
  await p
    .getByRole("button", { name: "Reproducir agua.webm", exact: true })
    .click();
  await range;
  await expect(p.locator("video").first()).toHaveJSProperty("readyState", 4);
  const privateFile = await visitorContext.request.get(
    base +
      `/api/public/cuerpos-agua/${ids.cuerpo}/archivos/${ids.imagenPrivada}/contenido`,
  );
  expect(privateFile.status()).toBe(404);
  await nav("Mapa interactivo");
  await filterPlaces();
  await p.locator('[data-map-ready="true"]').waitFor({ timeout: 30000 });
  await expect(
    p.getByText(
      "1 cuerpos de agua · Se incluyen todos los resultados de estos filtros.",
      { exact: true },
    ),
  ).toBeVisible();
  await p
    .getByRole("button", { name: names.cuerpo + " · Turbia", exact: true })
    .click();
  await expect(
    p.getByRole("link", { name: "Conocer este cuerpo de agua", exact: true }),
  ).toHaveAttribute("href", "/cuerpos-agua/" + ids.cuerpo);
  await p.screenshot({
    animations: "disabled", path: "tmp/public-mapa-real.png", fullPage: true });
  await p.goto(base + "/publicaciones/" + ids.publicacion);
  await expect(
    p.getByRole("heading", { name: names.titulo, exact: true }),
  ).toBeVisible();
  await expect(
    p.getByText(
      "Turbidez y caudal revisados para el portal. La información no certifica potabilidad.",
      { exact: true },
    ),
  ).toBeVisible();
  const evidenceResponse = await visitorContext.request.get(
    base +
      `/api/public/publicaciones/${ids.publicacion}/archivos/${ids.videoEvidencia}/contenido`,
    { headers: { Range: "bytes=0-15" } },
  );
  expect(evidenceResponse.status()).toBe(206);
  expect((await evidenceResponse.body()).length).toBe(16);
  const state = await visitorContext.request.get(
    base + `/api/public/cuerpos-agua/${ids.cuerpo}`,
  );
  const stateData = await state.json();
  expect(stateData.ultimoAnalisis.id).toBe(ids.publicacion);
  expect(stateData.historial.totalElements).toBe(2);
  expect(JSON.stringify(stateData)).not.toMatch(
    /tecnicoId|administradorId|OBSERVACIÓN PRIVADA|archivoExternoId|referenciaAlmacenamiento/,
  );
  await nav("Estadísticas");
  await expect(
    p.getByRole("heading", { name: "Una mirada al monitoreo", exact: true }),
  ).toBeVisible();
  await expect(
    p.getByText(/Distribuciones calculadas sobre los/),
  ).toBeVisible();
  await p.screenshot({
    animations: "disabled",
    path: "tmp/public-estadisticas-real.png",
    fullPage: true,
  });
  await p.setViewportSize({ width: 390, height: 844 });
  await expect
    .poll(() =>
      p.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
  await p.screenshot({
    animations: "disabled",
    path: "tmp/public-estadisticas-movil.png",
    fullPage: true,
  });
  await nav("Inicio");
  await expect(
    p.getByRole("heading", {
      name: "Conoce el estado de nuestros cuerpos de agua.",
      exact: true,
    }),
  ).toBeVisible();
  await expect
    .poll(() =>
      p.evaluate(() => document.documentElement.scrollWidth <= innerWidth),
    )
    .toBe(true);
  await p.screenshot({
    animations: "disabled", path: "tmp/public-inicio-movil.png", fullPage: true });
  await p
    .getByRole("button", { name: "Abrir navegación", exact: true })
    .click();
  await p.keyboard.press("Escape");
  await expect(
    p.getByRole("dialog", { name: "Navegación pública" }),
  ).not.toBeVisible();
  await p.setViewportSize({ width: 1440, height: 1000 });
  await api("PATCH", `/publicaciones/${ids.publicacion}/retirar`);
  allowed404.add("/api/public/publicaciones/" + ids.publicacion);
  await p.goto(base + "/publicaciones/" + ids.publicacion);
  await expect(p.getByRole("alert")).toContainText(
    "su publicación fue retirada",
  );
  expect(
    (
      await visitorContext.request.get(
        base +
          `/api/public/publicaciones/${ids.publicacion}/archivos/${ids.evidencia}/contenido`,
      )
    ).status(),
  ).toBe(404);
  await p.goto(base + "/cuerpos-agua/" + ids.cuerpo);
  await expect(p.locator(".body-heading .water-badge")).toHaveText("Muy clara");
  await expect(p.locator(".result-card").first()).toContainText("0");
  await api("PATCH", `/publicaciones/${ids.publicacionAnterior}/retirar`);
  await p.reload();
  await expect(
    p.getByText("Aún no hay resultados publicados", { exact: true }),
  ).toBeVisible();
  await expect(p.locator(".body-heading .water-badge")).toHaveText(
    "Sin muestreos",
  );
  expect(await p.locator(".result-card").count()).toBe(0);
  expect(security).toEqual([]);
  expect(errors).toEqual([]);
  expect(mixedContent).toEqual([]);
  fs.writeFileSync(
    "tmp/public-e2e-resultados.json",
    JSON.stringify(
      {
        success: true,
        https: base.startsWith("https:"),
        mixedContent,
        ids,
        names,
        events,
        errors,
        security,
        viewports: ["1440x1000", "390x844"],
        googleMaps: "tiles, filtros y marcador real verificados",
        range: "206 y contenido parcial verificados",
        historicalPoints: 2,
      },
      null,
      2,
    ),
  );
  console.log(
    "Portal real verificado:",
    events.length,
    "respuestas públicas GET, sin JWT; mapas, historial, multimedia Range, responsive y retiro. IDs:",
    JSON.stringify(ids),
  );
} catch (e) {
  await p
    .screenshot({
    animations: "disabled", path: "tmp/public-e2e-error.png", fullPage: true })
    .catch(() => {});
  fs.writeFileSync(
    "tmp/public-e2e-resultados.json",
    JSON.stringify(
      {
        success: false,
        ids,
        names,
        events,
        errors,
        security,
        url: p.url(),
        error: redact(e.message),
      },
      null,
      2,
    ),
  );
  console.error(redact(e.message));
  process.exitCode = 1;
} finally {
  try {
    for (const id of publications) {
      const pub = await api("GET", "/publicaciones/" + id);
      if (pub.estado === "PUBLICADA")
        await api("PATCH", `/publicaciones/${id}/retirar`);
    }
    for (const file of [ids.imagen, ids.video].filter(Boolean))
      await api(
        "PATCH",
        `/cuerpos-agua/${ids.cuerpo}/archivos/${file}/visibilidad-publica`,
        { publico: false },
      );
    if (ids.salida) {
      let trip = await api("GET", "/salidas-campo/" + ids.salida);
      if (trip.estado === "PROGRAMADA") {
        await api("PATCH", `/salidas-campo/${ids.salida}/estado`, {
          estado: "EN_PROGRESO",
        });
        trip = { ...trip, estado: "EN_PROGRESO" };
      }
      if (trip.estado === "EN_PROGRESO")
        await api("PATCH", `/salidas-campo/${ids.salida}/estado`, {
          estado: "FINALIZADA",
        });
    }
    if (ids.tecnico)
      await api("PATCH", `/usuarios/${ids.tecnico}/estado`, {
        estado: "INACTIVO",
      });
    console.log(
      "Demostraciones conservadas: publicaciones retiradas, archivos privados, salida finalizada y técnico inactivo.",
    );
  } catch (e) {
    console.error("Revisar cierre de demostraciones: " + redact(e.message));
    process.exitCode = 1;
  }
  await browser.close();
}
