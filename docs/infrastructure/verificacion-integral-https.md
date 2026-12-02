# Verificación integral en navegador por HTTPS

Ejecutada: 2026-12-02T00:04:17-04:00. Edge headless con Playwright, Docker real, dominios y CA instalados en Windows. Sin servidores Vite, mocks de API, ignoreHTTPSErrors, excepción TLS o reglas de resolución de prueba. NODE_EXTRA_CA_CERTS se usa solo para que el cliente API Node reconozca la CA; el navegador utiliza la confianza real de Windows.

## Resultados ejecutados

|Recorrido|Resultado|
|---|---|
|Panel administrativo/técnico|Correcto; 211 respuestas REST registradas|
|Portal público|Correcto; 46 respuestas GET públicas sin JWT|
|HTTPS/certificados|Aceptados sin excepciones de validación|
|Errores JavaScript inesperados|0 en ambos recorridos|
|Contenido mixto|0 solicitudes HTTP o avisos detectados desde páginas HTTPS|
|Google Maps|Tiles, selección de coordenadas, filtros y marcador correctos|
|Responsive|1440×1000 y390×844 sin desbordamiento comprobado|
|Datos originales|Conservados; solo se agregaron demostraciones propias|

## Panel: flujo completo por interfaz

Login como administrador; registro de usuario técnico, departamento, municipio, comunidad y cuerpo de agua; selección de ubicación en Google Maps; imagen principal y visibilidad; programación de salida con técnico/cuerpo asignados. Login como técnico; acceso a su salida, rechazo de la ruta de usuarios, registro de muestreo, cálculos preliminares/definitivos, imagen y video como evidencia, reproducción y envío a revisión.

Administración observó el muestreo indicando motivo. El técnico lo corrigió y reenvió. Administración aprobó, publicó el análisis, consultó los reportes y descargó un CSV con el filtro activo. Se comprobaron vistas móvil/escritorio y navegación de teclado. Se retiró la publicación, se verificó que la salida con muestreos no se pueda editar/eliminar, se finalizó la salida, se ocultó la imagen pública y se desactivó al técnico.

## Portal ciudadano

Inicio, catálogo, búsqueda/paginación, filtros geográficos dependientes y persistidos en URL, detalle, resultados, historial con dos mediciones ordenadas, gráficos, galería, ampliación de imagen, video206, publicaciones, estadísticas y mapa. Un muestreo posterior aprobado sin publicar no desplazó el último publicado. Los privados retornaron404. Retirar el último análisis recuperó el anterior; retirar ambos dejó SIN_MUESTREOS y estado vacío, sin ceros inventados. No se enviaron JWT/credenciales internas desde el portal.

## Evidencia y cierre de demostraciones

Administrativo: cuerpo1591, salida635, muestreo683, publicación83.
Público: cuerpo1590, salida634, muestreo680, publicaciones81/82.

Se verificaron nuevamente por API los estados finales: publicaciones RETIRADA, salidas FINALIZADA y técnicos INACTIVO. Los registros y la auditoría se conservan; no se eliminan datos/volúmenes. Las publicaciones de prueba ya no aparecen en el portal.

Las capturas de página completa podían capturar una transición del margen lateral al ajustar temporalmente el viewport. Se estabilizaron desactivando animaciones solo durante la captura; se verificó la geometría del formulario antes/después y se agregó una comprobación de no solapamiento en escritorio. No se cambió CSS, interfaz ni lógica de negocio.

Archivos locales ignorados: tmp/https-integral-admin.log, tmp/https-integral-publico.log, tmp/frontend-e2e-resultados.json, tmp/public-e2e-resultados.json y tmp/frontend-reporte.csv. Capturas: frontend-formulario-muestreo.png, frontend-formulario-mapa.png, frontend-reportes-movil.png, frontend-dashboard-escritorio.png, public-home-real.png, public-historial-real.png, public-mapa-real.png y public-inicio-movil.png, todas en tmp.

Se ejecutaron los escenarios E2E existentes, con instrumentación adicional de HTTPS/contenido mixto. La batería de421 tests unitarios/integración de etapas previas no se repitió en esta comprobación de navegador. No se instalaron runner ni CI/CD.

## Reproducir

Desde la raíz, con servicios/hosts/CA configurados y credenciales locales válidas en.env:

```powershell
$env:NODE_EXTRA_CA_CERTS=(Resolve-Path infrastructure/certs/ca/ca.crt).Path
$env:E2E_ENV_FILE='.env'
Remove-Item Env:E2E_PROXY_URL -ErrorAction SilentlyContinue
$env:E2E_BASE_URL='https://admin.aquacontrol.test'
npm run test:e2e --workspace frontend-admin
$env:E2E_ADMIN_URL='https://admin.aquacontrol.test'
$env:E2E_PUBLIC_URL='https://aquacontrol.test'
npm run test:e2e --workspace frontend-public
```

Estas pruebas crean demostraciones y conservan su auditoría. Usar la instalación local de verificación, no producción. No se detectaron errores funcionales en los recorridos ejecutados.
