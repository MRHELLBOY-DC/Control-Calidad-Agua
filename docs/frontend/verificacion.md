# Verificación ejecutada — frontend-admin

Fecha local:29 de noviembre de2026. Entorno Windows, Node24.19, npm11.17, Edge headless mediante Playwright, Docker Desktop y servicios reales de las etapas anteriores. Se conservó el proyecto Docker agua-stage2-verificacion, backend18088 y MySQL33316. El frontend de desarrollo se verificó en http://127.0.0.1:5173.

| Comprobación realmente ejecutada | Resultado |
|---|---|
| npm ci desde raíz | Correcto; instalación reproducible, auditoría npm sin vulnerabilidades reportadas |
| TypeScript estricto | Correcto |
| ESLint10 --max-warnings0 | Correcto; cero errores y advertencias |
| Vitest + React Testing Library | 48 pruebas en5 archivos, todas aprobadas |
| Build Vite administrativo | Correcto; módulos por ruta, sin aviso de tamaño de chunk |
| Build de frontend-public | Correcto; solo comprobación de regresión, sin cambios de código |
| OpenAPI real administrativo | 67 rutas verificadas; habilitado temporalmente y restaurado deshabilitado |
| Docker Compose existente | config --quiet válido; MySQL, backend y file-service ejecutándose |
| Imagen multistage Node24/Nginx | Construida correctamente con npm ci; sin credenciales locales en contexto |
| Nginx de la imagen | /, /reportes y /tecnico/muestreos/123 devuelven200 SPA; assets200 y caché; healthcheck healthy |
| /api en imagen estática | 503 intencionado hasta conectar el proxy principal futuro |
| Flujo E2E con backend real | APROBADO; 209 respuestas REST registradas sin errores HTTP inesperados ni errores de consola |
| Responsive |1440×1000 y390×844; sin desbordamiento horizontal de página |
| Google Maps | Tiles reales, marcador y selección de coordenadas verificados con la clave local de RestoSys |

## Cobertura de pruebas

Las48 pruebas cubren login y validaciones, mostrar contraseña, consulta /me, redirección por rol, rutas protegidas, rechazo al técnico de ruta administrativa, envío Bearer,401, expiración por expiresIn y limpieza de caché/almacenamiento. Incluyen400/401/403/404/409/500/503 en español, lectura de todas las páginas y protección CSV contra fórmulas.

Formularios: cascada departamento/municipio/comunidad y reinicio de descendientes; registro de cuerpo con coordenadas del marcador; salidas con técnicos/cuerpos; muestreo con valores de entrada sin resultados calculados enviados; envío a revisión rechazado si faltan análisis; multipart de archivos al backend; motivo obligatorio al observar; aprobación confirmada; publicación con vista previa de texto plano. Medidas: nueve fronteras de turbidez, negativos/no numéricos, Q=5×1.5×0.8=6, dimensiones inválidas, velocidad0, coordenadas y fechas. Mapas: clic/arrastre y fallback sin clave. Archivos: vacío, formato y tamaño.

Los dobles de API y mapas existen solo en src/test. La prueba de navegador no sustituye el backend por fixtures: usa login, usuarios, catálogos, salidas, muestreos, file-service y reportes reales.

## Flujo real ejecutado por interfaz

1. Login administrativo y lectura de indicadores reales.
2. Registro de técnico, departamento, municipio, comunidad y cuerpo de agua desde formularios.
3. Selección real en Google Maps y ajuste manual de coordenadas.
4. Carga PNG protegida, imagen principal y autorización pública.
5. Programación de salida con técnico/cuerpo existentes.
6. Login técnico, menú restringido y rechazo visual de /usuarios mediante manipulación de ruta.
7. Consulta de su salida y registro de borrador con NTU12.5 y caudal6 m³/s.
8. Carga de imagen y video WEBM; reproducción protegida comprobada en navegador.
9. Envío a revisión; observación administrativa con motivo.
10. Corrección técnica a50.1 NTU y reenvío; aprobación administrativa.
11. Publicación con artículo; consulta pública confirma MUY_TURBIA.
12. Consulta de los seis tipos de reporte, filtros territoriales, CSV completo con datos reales.
13. Revisión móvil390px y escritorio1440px, menú y navegación con teclado.
14. Retiro de publicación y404 en API pública; bloqueo de editar/eliminar salida con muestreos.
15. Inicio/finalización de salida; revocación pública del archivo general y404; desactivación del técnico de prueba.

Los registros se conservan; no se borraron datos ni volúmenes. La publicación final queda RETIRADA, el muestreo APROBADO e ineditable, salida FINALIZADA, técnico INACTIVO y la imagen general privada. IDs de la última ejecución:

- tecnico: 2054
- departamento: 1233
- municipio: 1231
- comunidad: 1231
- cuerpo: 1218
- imagen: 225
- salida: 496
- muestreo: 529
- evidencia: 226
- video: 227
- publicacion: 47

Las demostraciones de intentos intermedios también se conservaron; sus técnicos se desactivaron, publicaciones se retiraron, archivos generales se hicieron privados y salidas se cancelaron/finalizaron según sus muestreos. Únicamente se cambiaron estados de fixtures creados en esta etapa, sin eliminar historial ni modificar los registros previos.

## Incidencias corregidas

La primera combinación de ESLint/TypeScript no admitía TypeScript7; se resolvió con TypeScript6 para herramientas administrativas y conservación del workspace público7. npm ci inicialmente encontró un binario CSS en uso por Vite en Windows; se detuvo el servidor propio y la instalación final terminó correctamente. Se corrigió la asociación accesible de errores/ayudas con labels, un src blob vacío durante carga y el favicon ausente. Se eliminó un desbordamiento transitorio al cambiar de escritorio a móvil. Los scripts se ajustaron para esperar navegación y carga real de mapas antes de interactuar.

No hay errores pendientes detectados en las funciones implementadas. Limitaciones explícitas: JWT en memoria requiere login tras recarga; video protegido carga un blob completo bajo demanda; exportaciones recorren páginas de una API viva sin snapshot transaccional entre páginas; búsquedas de usuarios/descripciones descargan el conjunto filtrado completo y deberán paginarse en servidor si crece mucho. El Nginx de la imagen es estático y /api está reservado para el proxy futuro; el flujo completo actual usa Vite. No se midió carga masiva ni se realizó auditoría formal de accesibilidad.

La clave de Google Maps funcionó desde el origen local probado; no se inspeccionó ni cambió Google Cloud Console, facturación o sus restricciones. Deben revisarse para el dominio definitivo. Los resultados de turbidez no certifican potabilidad.

## Reproducir

[Guía de instalación, Docker y comandos](frontend-admin.md), [contratos/rutas](rutas.md) y [archivos creados/modificados](archivos-etapa.md). Desde raíz:

```powershell
npm ci
npm run typecheck --workspace frontend-admin
npm run lint --workspace frontend-admin
npm run test --workspace frontend-admin
npm run build --workspace frontend-admin
# Levantar servicios existentes con el mismo archivo y proyecto usados previamente.
docker compose --env-file .env -f infrastructure/compose.yaml up -d
npm run dev:admin
# En otra terminal, con credenciales locales de verificación en .env:
$env:E2E_ENV_FILE='.env'
$env:E2E_BASE_URL='http://127.0.0.1:5173'
npm run test:e2e --workspace frontend-admin
```

Evidencia local ignorada: tmp/frontend-tests.log, frontend-typecheck.log, frontend-lint.log, frontend-build.log, frontend-install.log, frontend-public-regresion.log, frontend-openapi.log, frontend-docker-build.log, frontend-docker-http.json y frontend-e2e-resultados.json. Capturas: frontend-login.png, frontend-formulario-mapa.png, frontend-formulario-muestreo.png, frontend-dashboard-escritorio.png, frontend-dashboard-movil.png y frontend-reportes-movil.png. Los archivos se encuentran en tmp; no contienen contraseñas o tokens. Los procesos de preview y el contenedor estático de prueba se cierran al finalizar; los tres servicios anteriores permanecen ejecutándose.
