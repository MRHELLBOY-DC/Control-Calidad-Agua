# AquaControl — portal público

Aplicación independiente en frontend-public, en español y exclusivamente de lectura. Identidad provisional AquaControl, con título Sistema de Control de Calidad de Agua. Proyecto universitario; no representa una institución gubernamental ni certifica condiciones sanitarias.

## Instalar y ejecutar

Recomendado Node24, probado24.19. Se reutiliza el monorepo npm y su lockfile; dependencias con las mismas versiones compatibles del panel administrativo.

```powershell
# Desde raíz:
npm ci
Copy-Item frontend-public/.env.example frontend-public/.env.local
# Editar destino del backend y clave de navegador Google Maps.
npm run dev:public
```

Por defecto http://127.0.0.1:5174. VITE_API_URL=/api y VITE_DEV_API_TARGET=http://127.0.0.1:8080; Vite solo reenvía /api/public al backend. En la verificación se reutilizó backend18088 del proyecto agua-stage2-verificacion. El puerto5173 estaba ocupado por otra aplicación; se ejecutó el panel en5178 mediante npm run dev --workspace frontend-admin -- --port 5178 y se configuró el enlace público a ese origen. No se detuvo la otra aplicación.

Para iniciar los microservicios use el mismo nombre de proyecto y archivo local de su instalación anterior:

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml up -d
npm run dev:admin
# Otra terminal:
npm run dev:public
```

No borrar volúmenes. Cambiar el nombre de proyecto puede crear una instalación diferente. Detener Vite antes de repetir npm ci en Windows si un binario nativo está en uso.

## Dependencias y organización

React19, TypeScript6.0.3 estricto, Vite8, React Router7, Tailwind4, componentes shadcn/ui adaptados sobre Radix Dialog/Slot, Lucide, Axios, TanStack Query5 y Recharts3. Google Maps mediante @vis.gl/react-google-maps sustituye Leaflet/React Leaflet/OpenStreetMap por instrucción explícita. TypeScript6 coincide con las herramientas ESLint10/typescript-eslint8 del panel; no se usa la API nativa de TypeScript7 incompatible con ese linter.

app contiene router/providers; features incluye inicio, cuerpos-agua, mapa, publicaciones y estadisticas; components separa ui/layout/charts/maps/shared. services/api es una frontera pública independiente. No importa auth, sesión ni servicios del panel. Tipos propios reflejan los DTO de PortalPublicoController y RespuestasPublicas; no se crearon endpoints o modelos JSON alternativos. Rutas, mapas y gráficos se cargan por módulos diferidos. Ilustraciones SVG propias en public, identificadas como ilustraciones cuando falta una fotografía autorizada.

El encabezado y pie enlazan Inicio, Cuerpos de agua, Mapa, Publicaciones, Estadísticas y Acerca. El acceso administrativo es un enlace configurable, sin autenticación ni controles de gestión dentro del portal.

## Variables

| Variable | Propósito |
|---|---|
| VITE_API_URL | /api; base pública del backend, sin duplicar prefijo |
| VITE_DEV_API_TARGET | Destino del proxy solo en desarrollo |
| VITE_ADMIN_URL | Enlace al panel; solo HTTP(S) o ruta relativa |
| VITE_GOOGLE_MAPS_API_KEY | Clave de navegador para Maps JavaScript API |
| VITE_GOOGLE_MAPS_MAP_ID | Map ID propio; desarrollo usa DEMO_MAP_ID si falta |
| VITE_COLLECTION_MAX_RECORDS | Límite explícito de colección completa,5000 por defecto, máximo20000 |
| PUBLIC_API_UPSTREAM | Variable del contenedor Nginx, http://backend-admin:8080 por defecto |
| PUBLIC_DIAGNOSTICS | false por defecto; true habilita cabecera local de instancia |
| PUBLIC_INSTANCE_ID | Identificador local validado para diagnóstico |

Las variables VITE son visibles en el JS compilado. La clave Google es de navegador, debe restringirse por origen/API en Google Cloud y no equivale a un secreto interno. Se reutilizó la clave local ya probada del panel/RestoSys únicamente en frontend-public/.env.local, ignorado por Git. No se modificó RestoSys ni Google Cloud Console. Nunca incluir claves de file-service, MySQL, firma JWT o contraseñas administrativas.

## Lectura, caché y visibilidad

Axios usa una instancia independiente: solo GET a rutas explícitas /public; rechaza escrituras/rutas ajenas y elimina Authorization y X-Service-Key. No hay login, almacenamiento de sesión ni acceso directo a file-service. URLs multimedia deben coincidir con las rutas públicas numéricas devueltas por el backend; se rechazan URLs remotas/UUID arbitrarios.

El catálogo pagina en servidor (9 tarjetas), con filtros/orden en URL y búsqueda con debounce300ms. Departamentos → municipios → comunidades reinicia descendientes. Listado de publicaciones pagina de6, con fechas de realización y orden explícito de publicación o muestreo.

Mapa, distribuciones estadísticas e historial consultan páginas de100 con máximo dos solicitudes simultáneas por colección, cancelación y límite explícito. No se presenta un conjunto parcial como completo. Se rechazan cambios de total y duplicados entre páginas, solicitando actualizar. Las páginas de una API viva no forman un snapshot transaccional común; si cambian datos manteniendo total/IDs, solo se garantiza cada respuesta individual.

Consultas activas pequeñas se revalidan cada30s, al recuperar foco y al navegar. Colecciones de más de100 elementos no se descargan periódicamente completas; se actualizan al recuperar foco si están obsoletas, cambiar filtros o usar Actualizar puntos/indicadores. El detalle verifica vigencia antes de mostrar caché al entrar; errores404 ocultan contenido anterior. Una retirada concurrente puede tardar hasta la siguiente revalidación en la interfaz. El backend revalida cada descarga; no pueden revocarse bytes ya entregados.

La API pública cuenta departamentos registrados, no departamentos efectivamente monitoreados: las etiquetas reflejan esa diferencia. Publicaciones equivale a análisis publicados vigentes porque existe una publicación única por muestreo y la vista exige ambos estados. No se muestran conteos privados ni observaciones administrativas.

## Multimedia

Imágenes con lazy loading, alt y alternativa gráfica propia. Galería ampliada mediante Radix Dialog, navegación por botones/teclas y cierre Escape. Videos sin src antes de pulsar Reproducir; después HTML video usa ruta pública con preload=metadata, controles y pantalla completa. No se crea blob ni se descarga todo el video de antemano. HTTP Range y Content-Range se conservan en backend y Nginx.

Las imágenes generales requieren opt-in administrativo. Evidencias solo están disponibles con publicación vigente. Las tarjetas de publicaciones utilizan la imagen principal pública del cuerpo; como el listado devuelve archivos vacíos, la consulta de cuerpo se comparte en caché por ID y queda limitada a las tarjetas visibles. Los artículos se renderizan como texto React, sin HTML arbitrario.

## Pruebas y compilación

```powershell
npm run typecheck --workspace frontend-public
npm run lint --workspace frontend-public
npm run test --workspace frontend-public
npm run build --workspace frontend-public
# Navegador real: servicios y ambos Vite iniciados, Edge instalado.
$env:E2E_ENV_FILE='.env'
$env:E2E_PUBLIC_URL='http://127.0.0.1:5174'
$env:E2E_ADMIN_URL='http://127.0.0.1:5173'
npm run test:e2e --workspace frontend-public
```

El archivo local de E2E debe contener BOOTSTRAP_ADMIN_EMAIL/PASSWORD de un administrador real de pruebas. La prueba usa la API administrativa y el panel para preparar su demostración, y un contexto de navegador separado anónimo para el portal. Crea y conserva registros, retira sus publicaciones, hace privados los archivos, finaliza la salida y desactiva el técnico al terminar. Solo escribe IDs, resultados y capturas en tmp ignorado; no tokens ni contraseñas. Los dobles de datos existen únicamente en src/test. Resultados reales en [verificación](verificacion-publica.md).

## Docker y múltiples instancias

```powershell
docker build -f frontend-public/Dockerfile -t agua-frontend-public:local .
# Complemento opcional sobre los servicios ya existentes:
docker compose --env-file .env -f infrastructure/compose.yaml -f infrastructure/compose.public.yaml --profile portal up -d --build
```

Contexto de build: raíz, para npm ci con lockfile común. Node24 compila; Nginx sirve estáticos, comprime CSS/JS/JSON/SVG y responde GET /healthz. Las rutas profundas usan fallback SPA; assets tienen caché prolongada y el HTML requiere revalidación. .dockerignore excluye entornos locales. La clave de Maps puede suministrarse mediante BuildKit --secret id=google_maps_browser_key,env=VITE_GOOGLE_MAPS_API_KEY; no aparece en ARG/historial, pero seguirá siendo visible en el JS de navegador. Sin clave se mantiene el catálogo y fallback del mapa.

El Nginx del portal conecta únicamente GET /api/public/** con el backend configurado, elimina cabeceras de credenciales, conserva Range y no almacena contenido multimedia. Escrituras405; rutas administrativas/api ajenas404. Es un adaptador local para servir la SPA con el mismo origen, sin configurar el proxy inverso principal, dominios, SSL o balanceador.

Una sola imagen puede iniciarse dos veces en la red acceso-local de su proyecto Compose:

```powershell
# Sustituir agua-verificacion_acceso-local por la red de SU instalación existente.
docker run -d --name frontend-public-1 --network agua-verificacion_acceso-local -p 127.0.0.1:5176:80 -e PUBLIC_DIAGNOSTICS=true -e PUBLIC_INSTANCE_ID=portal-1 agua-frontend-public:local
docker run -d --name frontend-public-2 --network agua-verificacion_acceso-local -p 127.0.0.1:5177:80 -e PUBLIC_DIAGNOSTICS=true -e PUBLIC_INSTANCE_ID=portal-2 agua-frontend-public:local
```

Ambas usan el mismo backend y assets, sin sesiones, archivos subidos ni estado mutable de aplicación dentro del contenedor. Solo la configuración inicial Nginx se resuelve desde variables de entorno. No duplicar fuentes. X-AquaControl-Instance se activa solo con PUBLIC_DIAGNOSTICS=true; valor1..64 caracteres alfanuméricos/punto/guion/guion bajo, validado antes de arrancar. Deshabilitarlo fuera de pruebas locales. PUBLIC_API_UPSTREAM debe ser origenHTTP(S) sin rutas, credenciales o parámetros.

Script reproducible de dos instancias, sin tocar volúmenes:

```powershell
python -X utf8 infrastructure/scripts/verificar-portal-publico-docker.py --env-file .env --project agua-verificacion --image agua-frontend-public:local --backend-url http://127.0.0.1:8080 --fixture-file tmp/public-e2e-ids.json
```

La opción fixture-file es opcional; habilita comprobación real de videoRange republicando temporalmente solo la demostración cuyo título/ID coinciden, y restaurando el estado retirado. El script verifica imagen/HTML iguales, mismo backend, healthchecks, cabeceras distintas, acceso de lectura, bloqueo de escritura y retira sus contenedores temporales. No implementa balanceo. Ver [mapa](mapa-interactivo.md), [rutas](rutas-publicas.md), [resultados](visualizacion-resultados.md) e [inventario](archivos-etapa-publica.md).
