# Frontend administrativo y técnico

Aplicación React19 + TypeScript estricto + Vite8, en español. Reutiliza el monorepo npm y el backend existente. Se implementan los módulos administrativos y el espacio técnico, sin modificar frontend-public ni crear endpoints.

## Preparación y desarrollo

Recomendado Node24 (probado24.19). Compatibilidad declarada: Node22.13+,24 o26+. Ejecutar desde la raíz:

```powershell
npm ci
Copy-Item frontend-admin/.env.example frontend-admin/.env.local
# Editar .env.local con el destino LOCAL de backend y una clave de navegador Google Maps.
npm run dev:admin
```

El frontend escucha http://127.0.0.1:5173. VITE_API_URL=/api evita duplicar /api; el proxy de Vite reenvía a VITE_DEV_API_TARGET (por defecto http://127.0.0.1:8080). En la verificación local se utilizó18088. No hay datos simulados en producción: una falla del backend muestra error o estado vacío.

Iniciar los servicios con la configuración local de la etapa anterior:

```powershell
docker compose --env-file .env -f infrastructure/compose.yaml up -d
```

No cambiar el nombre de proyecto de una instalación existente ni borrar volúmenes. El bootstrap administrativo depende de las variables locales documentadas en el README. Iniciar sesión con el usuario administrador realmente registrado; no se incluyen credenciales de demostración en el código.

## Dependencias y arquitectura

React Router7 separa rutas por rol. Axios centraliza base, Bearer, cancelación y traducción de errores. TanStack Query5 administra consultas, mutaciones e invalidación. Formularios con React Hook Form7, resolvers7 y Zod4. Tailwind4 + componentes shadcn/ui adaptados sobre Radix Dialog/Slot, CVA, clsx y tailwind-merge. Lucide para iconos y Recharts3 para gráficos. Google Maps mediante @vis.gl/react-google-maps1.10 reemplaza Leaflet/OpenStreetMap por instrucción del usuario.

TypeScript6.0.3 en frontend-admin y en las herramientas comunes: typescript-eslint8 no admite la API nativa de TypeScript7. Durante la etapa administrativa frontend-public conservaba su dependencia original7; la etapa del portal público también adopta6.0.3 para usar el mismo conjunto compatible de herramientas. ESLint10 y Vitest5 son compatibles con Node24. package-lock.json fija instalaciones reproducibles. La configuración inicial de oxlint se conserva, aunque el comando lint administrativo ejecuta ESLint.

src/app contiene router y providers; features contiene auth, dashboard, usuarios, departamentos, municipios, comunidades, localidades compartidas, cuerpos-agua, salidas-campo, muestreos, publicaciones y reportes. components agrupa UI, layout, charts, maps y shared. hooks reutiliza consultas/catálogos y mutaciones. services centraliza HTTP/sesión; types refleja DTO reales y schemas valida entradas. Rutas y gráficos se cargan mediante módulos dinámicos. No se añaden controladores ni migraciones backend.

Los DTO y parámetros se revisaron contra controladores Java, documentación existente y el OpenAPI real (67 rutas). La especificación permanece deshabilitada por defecto; se activó temporalmente para la revisión con JWT administrativo y se restauró a false.

## Contratos y decisiones

- Usuarios solo ofrece paginación; nombre/correo/rol/estado se filtran localmente después de descargar todas sus páginas. No se envían filtros que el servidor ignore.
- La búsqueda de descripciones de salidas también filtra todas las páginas del conjunto previamente limitado por filtros reales. No es una búsqueda limitada a la página visible.
- Selectores de departamentos/municipios/comunidades reinician descendientes al cambiar padre. Técnicos utilizan cuerpos obtenidos de sus asignaciones, sin consultar catálogos administrativos protegidos.
- Salidas con muestreos: edición/eliminación deshabilitadas; cambios de estado siguen las transiciones reales. El backend conserva la autoridad.
- Muestreos: UTC explícito en fecha/hora. Los análisis completos se envían solo con sus entradas. La clasificación y A/Q en pantalla son preliminares con números JavaScript; backend BigDecimal devuelve los valores definitivos. Borradores admiten análisis ausentes; caudal parcial exige completar o vaciar sus tres entradas.
- Guardar un borrador abre su detalle para asociar evidencias. Si guardar y enviar logra persistir pero falla el envío, se conserva el ID y se abre el detalle, evitando repetir el POST de creación.
- Solo técnicos editan BORRADOR/OBSERVADO. Administración observa con motivo obligatorio o aprueba sin cambiar mediciones. Aprobar no publica.
- Publicaciones: texto plano, título200 y artículo opcional12000, sin HTML arbitrario; vista previa mediante nodos de texto React. Retiro requiere confirmación y no elimina historial. Republicar reutiliza el ID.
- Reportes consultan todas las páginas filtradas antes de habilitar CSV y gráficos. La tabla pagina localmente. Exporta el total descargado con columnas aplanadas, UTF-8/BOM y neutralización de fórmulas; nunca una página parcial presentada como reporte completo. Sin medición se muestra Sin datos y se exporta vacío. No se inventa un endpoint de exportación.
- Evolución histórica: una serie por cuerpo, sin mezclar mediciones de cuerpos diferentes; se solicita acotar a cinco cuerpos para legibilidad. Barras muestran hasta12 registros con aviso. Los promedios/conteos son los del backend; aprobados y publicados son estados distintos.

## Google Maps

Variables visibles para el navegador:

| Variable | Uso |
|---|---|
| VITE_API_URL | Base REST; /api por defecto |
| VITE_DEV_API_TARGET | Destino del proxy, solo desarrollo |
| VITE_GOOGLE_MAPS_API_KEY | Clave de navegador para Maps JavaScript API |
| VITE_GOOGLE_MAPS_MAP_ID | Map ID propio opcional; DEMO_MAP_ID para desarrollo |
| VITE_FILE_MAX_IMAGE_BYTES | 10485760, debe coincidir con el backend |
| VITE_FILE_MAX_VIDEO_BYTES | 104857600, debe coincidir con el backend |

Se reutilizó la clave encontrada en el .env del frontend RestoSys únicamente en frontend-admin/.env.local, ignorado por Git. Se verificaron tiles reales, clic y actualización de coordenadas desde127.0.0.1:5173. No se modificó RestoSys ni su configuración en Google Cloud. La carga depende de API habilitada, facturación y restricciones del proyecto. La clave de Maps JavaScript se entrega al navegador: debe restringirse a los orígenes autorizados y a esa API; no equivale a una credencial interna de servidor. Antes del dominio definitivo revisar restricciones en Cloud Console. Referencia: [seguridad de Google Maps](https://developers.google.com/maps/api-security-best-practices).

Mapa con marcador arrastrable y coordenadas manuales validadas. Los mapas de salidas encuadran sus puntos. Atribución/controles originales de Google conservados. Si falta clave, falla autenticación o no termina la carga, se informa en español y se conserva el ingreso manual. No se instala Leaflet ni se consume OpenStreetMap.

## Archivos protegidos

La carga usa multipart file en backend-admin; progreso por archivo, validación previa de MIME/extensión/tamaño, validación real definitiva en file-service. No hay credencial interna en VITE. Imágenes y videos protegidos se obtienen con Axios/Bearer y se representan mediante URL blob temporal, revocada al desmontar. Videos se descargan al solicitar Cargar video protegido antes de reproducirse; esta estrategia puede usar hasta el tamaño máximo de video en memoria y no realiza streaming Range desde el reproductor. El backend conserva su soporte Range. No se introduce token en URLs multimedia ni se persisten sus blobs. La sesión JWT se conserva por pestaña según autenticacion.md.

La galería de cuerpos permite seleccionar imagen principal y activar/revocar visibilidad pública de cada archivo. Evidencias solo admiten cambios en estados editables; administración tiene galería de consulta. HTTP202 de eliminación informa que el retiro fue aceptado y la eliminación física puede quedar en cola.

## Verificación y comandos

```powershell
npm run typecheck --workspace frontend-admin
npm run lint --workspace frontend-admin
npm run test --workspace frontend-admin
npm run build --workspace frontend-admin
```

Vitest + Testing Library prueban formularios, auth/permisos, mapas, archivos, revisión, publicación y cálculos. Usan fixtures solo en src/test; las pantallas reales no tienen fallback de datos ficticios.

Prueba de navegador adicional con Playwright y Edge instalado (servicios y Vite deben estar iniciados):

```powershell
$env:E2E_ENV_FILE='.env' # archivo LOCAL con bootstrap email/password de verificación
$env:E2E_BASE_URL='http://127.0.0.1:5173'
npm run test:e2e --workspace frontend-admin
```

Opcional E2E_BROWSER_CHANNEL=chrome si Chrome está instalado. La prueba crea registros de demostración, guarda IDs/capturas en tmp ignorado y no elimina datos. Al terminar retira su publicación, finaliza su salida y desactiva su técnico de prueba. No guarda tokens ni contraseñas. Si se interrumpe, revisar IDs/resultados para completar sus transiciones administrativas. Ver [resultado ejecutado](verificacion.md).

## Imagen Docker y siguiente integración

```powershell
docker build -f frontend-admin/Dockerfile -t agua-frontend-admin .
docker run --rm -p 127.0.0.1:5175:80 agua-frontend-admin
```

Contexto de build: raíz del monorepo para usar el lockfile común. Node24 instala con npm ci y compila; Nginx sirve los estáticos con fallback SPA. .dockerignore excluye node_modules, dist, target y archivos .env locales. Las variables VITE son parámetros públicos de build; los valores cambian al reconstruir. La clave de Google no se incorpora al build Docker por defecto. Opcionalmente BuildKit acepta --secret id=google_maps_browser_key,env=VITE_GOOGLE_MAPS_API_KEY, tomando la variable del proceso local. Esto evita incluirla en ARG/historial de build, pero la clave de navegador seguirá siendo visible en el JS generado; usar una clave restringida, nunca secretos internos.

No se configura el proxy inverso principal en esta etapa. La imagen es SPA estática: /api devuelve503 hasta que el proxy futuro enrute /api al backend en el mismo origen. Para usar todas las funciones ahora ejecutar Vite con su proxy de desarrollo. No se añade frontend-admin a Compose ni se publican puertos de file-service. No hay dominios, SSL, balanceador ni GitHub Actions.
