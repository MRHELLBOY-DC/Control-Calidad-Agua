# Verificación ejecutada — portal público AquaControl

Ejecutada el30 de noviembre de2026 en Windows, Node24.19/npm11.17, Edge headless con Playwright, MySQL8.4 y Docker Desktop. Se reutilizaron servicios, bases, archivos y volúmenes de agua-stage2-verificacion. Backend18088, MySQL33316, file-service interno8081. El panel se inició en5178 porque5173 correspondía a otra aplicación; esa aplicación no se detuvo. Portal en5174.

| Comprobación realmente ejecutada | Resultado |
|---|---|
| npm install y npm ci desde raíz | Correctos; instalación limpia con lockfile, auditoría npm sin vulnerabilidades reportadas |
| TypeScript estricto de ambos frontends | Correcto |
| ESLint de ambos workspaces, cero advertencias permitidas | Correcto |
| Vitest público |52 pruebas aprobadas en4 archivos |
| Regresión Vitest del panel |48 pruebas aprobadas en5 archivos |
| Total frontend ejecutado |100 pruebas aprobadas |
| npm run build, ambos workspaces | Correcto; módulos diferidos y sin avisos de chunks grandes |
| Compose existente y complemento portal | config --quiet válido |
| Flujo en navegador real |APROBADO: 49 respuestas públicas GET registradas; sin JWT/credenciales internas ni errores inesperados de consola |
| Google Maps | Tiles, filtros, encuadre y popup de marcador reales verificados en5174 |
| Galería y video | Ampliación, cierre por teclado y video206; no se solicita antes de pulsar Reproducir |
| Responsive |1440×1000 y390×844 sin desbordamiento horizontal |
| Imagen Docker pública final | Construida con Node24, npm ci y Nginx |
| Dos instancias Docker |Mismo ID de imagen, HTML y backend; ambos healthchecks healthy |
| Diagnóstico | X-AquaControl-Instance diferente en cada instancia, deshabilitado por defecto |
| Límites Docker |POST público405, rutas administrativas404, configuración inválida rechazada al arrancar |
| Streaming en ambas instancias |206, Content-Range y16 bytes exactos comparados con el video original |

No se cambiaron fuentes backend, migraciones, file-service o frontend-admin. El ajuste de TypeScript público/lockfile y la nota de compatibilidad documental no alteran el panel. No se implementó balanceador, proxy principal, certificados o CI/CD. No se eliminaron registros ni volúmenes.

## Pruebas unitarias y de componentes

Cobertura: inicio con indicadores reales del contrato, fallo de estadísticas sin ceros ficticios, catálogo, búsqueda con debounce, filtros geográficos dependientes y reinicio de descendientes, paginación y parámetros URL, catálogo vacío, cuerpo sin análisis, valores0 medidos, historia completa y fechas, galería pública, texto de artículos escapado, publicación retirada con caché previa, navegación y página404 para rutas de gestión.

Se probaron seis clasificaciones con texto/color, galería ampliada con flechas, video sin src hasta interacción, fallback propio, Google Maps centrado en Bolivia/popup/fallback sin clave, colección completa con dos solicitudes concurrentes como máximo, límite explícito, cambio de totales y duplicados entre páginas, rechazo de rutas ajenas y POST/PUT/PATCH/DELETE antes de enviar HTTP, eliminación de Authorization y ausencia de credenciales.

La distribución estadística se probó con101 cuerpos en dos páginas, asegurando que la categoría de la última página participe. Los dobles de API/mapas están exclusivamente en src/test; la aplicación real no usa datos simulados ni fallback de estadísticas.

## Flujo real de publicación y consulta

Se inició sesión en el panel como administrador y se registró un cuerpo mediante su formulario real. La API autenticada preparó técnico/localidades/asignación y archivos; el técnico registró el muestreo principal, subió evidencia y lo envió a revisión desde la interfaz. Administración aprobó y publicó desde el panel. Se añadieron una medición anterior publicada con NTU0/Q0 y una posterior aprobada sin publicar con NTU999, para probar que no se filtran resultados privados.

Se publicó el muestreo reciente antes del antiguo: el portal mantuvo como último el de fecha de muestreo más reciente, no el de publicación más reciente. Se consultaron inicio, catálogo/búsqueda/página2, filtros persistidos tras recarga, detalle, tabla/gráficos con dos puntos cronológicos, galería, publicación/artículo, estadísticas y mapa con un marcador filtrado.

Se amplió una imagen y se cerró con Escape. Un video general WEBM se solicitó solo después del clic, devolvió206 y se reprodujo. Se comprobó Range de evidencia MP4 y se rechazó404 para un archivo general privado. Las respuestas públicas no contienen observaciones, usuarios internos, UUID ni referencias físicas.

Retirar la publicación más reciente produjo404 en su detalle/evidencia y recuperó el análisis anterior de0NTU. Retirar ambas produjo SIN_MUESTREOS y estado vacío, sin representar ausencia como0. Se comprobaron menú móvil/Escape y navegación de teclado.

Datos conservados de la última ejecución:

- tecnico: 2058
- departamento: 1237
- municipio: 1235
- comunidad: 1235
- cuerpo: 1222
- imagen: 241
- video: 242
- imagenPrivada: 243
- salida: 500
- muestreo: 536
- evidencia: 244
- videoEvidencia: 245
- anterior: 537
- privado: 538
- publicacion: 52
- publicacionAnterior: 53

Las publicaciones quedan RETIRADA, muestras APROBADO, salida FINALIZADA, técnico INACTIVO y archivos generales privados. El registro posterior aprobado sin publicar permanece privado. Intentos intermedios también se conservan con cierre de sus demostraciones; no se eliminó historial. El verificador Docker republicó temporalmente solo la demostración validada para probar Range y restauró RETIRADA al terminar.

## Docker y preparación para réplicas

Se levantaron dos contenedores temporales desde la misma imagen final, en la red acceso-local existente. Se compararon ID de imagen y hash del HTML, respuesta estadística del mismo backend, cabeceras portal-1/portal-2, rutas profundas SPA, favicon y /healthz. Se comprobaron GET público,405 al escribir y404 en /api/usuarios.

En cada instancia se solicitó bytes=0-15 de un video autorizado y se comparó el contenido con los16 bytes iniciales del archivo fuente. Al restaurar el retiro, ambas respondieron404 para la publicación. Una instancia temporal sin diagnóstico confirmó ausencia de cabecera; IDs con espacios y upstream con ruta fueron rechazados. Todos los contenedores temporales fueron retirados sin tocar los volúmenes de servicios existentes.

El Nginx incluido es el servidor de la SPA con un adaptador limitado a GET /api/public/**. No es el proxy principal ni balanceador. No almacena datos de aplicación, sesiones o archivos de usuarios; la configuración de arranque es efímera por instancia.

## Incidencias resueltas y límites

Se ajustaron las etiquetas accesibles de los selectores tras comprobarlas con el navegador real. Se corrigieron tipos de filtros URL y se preservaron finales de línea LF en el script de inicio Linux; .gitattributes ya exige LF para .sh. Se ajustó la espera del healthcheck para no confundir una conexión temprana con fallo del contenedor.

Docker Desktop presentó una vez un error de snapshot de caché al exportar la imagen. Se reconstruyó correctamente con --no-cache --provenance=false; no se borraron cachés globales/volúmenes ni se reinició Docker o los servicios existentes. La construcción y las pruebas finales de la imagen sí terminaron correctamente.

No hay errores pendientes detectados. Límites explícitos: consultas paginadas vivas sin snapshot global; colecciones mayores que el límite muestran error sin truncar; revalidación periódica/caché puede demorar la retirada visible hasta el siguiente refresco, aunque nuevas solicitudes de contenido se autorizan en backend. No se puede recuperar contenido ya descargado. No se midió carga masiva ni se realizó auditoría formal de accesibilidad.

La clave Google funcionó en el origen probado; no se inspeccionó ni cambió Google Cloud Console. Antes de otros orígenes/dominios deben revisarse restricciones de la clave y Maps JavaScript API. La clasificación de turbidez es provisional y no certifica potabilidad.

## Reproducir

[Guía y comandos](frontend-public.md), [rutas](rutas-publicas.md), [mapa](mapa-interactivo.md), [resultados](visualizacion-resultados.md), [inventario completo](archivos-etapa-publica.md).

```powershell
npm ci
npm run typecheck --workspace frontend-public
npm run lint --workspaces
npm run test --workspaces
npm run build
# Servicios con el MISMO archivo/nombre de proyecto de su instalación.
docker compose --env-file .env -f infrastructure/compose.yaml up -d
npm run dev:admin
# Otra terminal:
npm run dev:public
# Otra terminal, con credenciales locales de prueba:
$env:E2E_ENV_FILE='.env'
$env:E2E_ADMIN_URL='http://127.0.0.1:5173'
$env:E2E_PUBLIC_URL='http://127.0.0.1:5174'
npm run test:e2e --workspace frontend-public
```

Si5173 está ocupado, usar npm run dev --workspace frontend-admin -- --port 5178 y ajustar E2E_ADMIN_URL/VITE_ADMIN_URL. En esta ejecución se usó tmp/auth.env local ignorado y el proyecto agua-stage2-verificacion, sin cambiarlo.

Evidencia local ignorada en tmp: public-tests-all.log, public-typecheck.log, public-admin-typecheck.log, public-lint-all.log, public-build-all.log, public-ci.log, public-e2e-resultados.json, public-e2e-final.log, public-docker-resultados.json, public-docker-build-final.log y public-docker-http-final.log. Capturas: public-home-real.png, public-historial-real.png, public-mapa-real.png, public-estadisticas-real.png, public-inicio-movil.png y public-estadisticas-movil.png. No contienen tokens/contraseñas; los IDs/lecturas corresponden a demostraciones explícitas.

Al finalizar se cierran únicamente los procesos Vite iniciados para esta verificación. MySQL, backend y file-service siguen ejecutándose; la aplicación que ocupaba5173 no se modifica.
