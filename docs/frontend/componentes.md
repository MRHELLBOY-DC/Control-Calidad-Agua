# Componentes y patrones de interfaz

| Componente | Responsabilidad |
|---|---|
| AppLayout | Sidebar por rol, navbar, sesión, navegación móvil, skip-link y pie institucional |
| Button | Variantes institucionales del patrón shadcn/ui con Slot y CVA |
| Modal | Radix Dialog, portal, foco, Escape, título/descripción y cierre accesible |
| PageHeader | Título, descripción y acción de la pantalla |
| DataTable | Columnas tipadas, cabeceras semánticas, contenedor horizontal para móvil y estado vacío |
| Pagination | Página, rango y total del conjunto correspondiente |
| SearchInput | Búsqueda con nombre accesible |
| FilterPanel / SelectFilter / ResourceFilters | Filtros reales y dependencias geográficas |
| LocalidadSelects | Cascada geográfica con reinicio de descendientes |
| Field / FormSection | Etiquetas, aria-describedby, aria-invalid, errores y organización de formularios |
| MultiSelect | Checkboxes accesibles con búsqueda y selección múltiple |
| ConfirmDialog | Confirmación de acciones, estado pendiente y variante destructiva cuando corresponde |
| StatusBadge | Etiquetas de estado y turbidez en español; significado no depende solo del color |
| StatCard | Indicadores reales del backend |
| LoadingSpinner / EmptyState / ErrorState | Carga anunciada, ausencia de datos y error recuperable |
| ToastProvider | Notificaciones de éxito/error con región aria-live y cierre |
| FileUploader | Validación previa, multipart, progreso y prevención de reintentos automáticos |
| MediaGallery | Blobs protegidos, descarga, eliminación, imagen principal y visibilidad pública |
| MapPicker | Google Maps, selección por clic/arrastre, puntos de salidas y fallback manual |
| DistributionChart / Bars / ReportHistory | Gráficos reales con etiquetas, unidades y series separadas por cuerpo |
| ProtectedRoute / RoleGuard | Acceso visual por sesión y rol; backend sigue siendo autoridad |

Módulo localidades comparte la pantalla base entre departamentos, municipios y comunidades. Formularios de cuerpos, salidas, muestreos y publicaciones mantienen schemas propios para no duplicar reglas de entrada. No se copian entidades backend a componentes.

Diseño institucional personalizado: azul oscuro #0F172A, azul #0284C7, verde #059669, fondo #F8FAFC, blanco y secundario #64748B. Identidad de gota/ondas realizada como SVG/CSS, iconos Lucide consistentes. Sidebar se contrae en escritorio; en móvil usa panel con manejo de foco, Tab/Escape y contenido principal inert. Diálogos gestionan foco con Radix. Foco visible, inputs etiquetados, tablas semánticas y mensajes que no dependen solo del color. Se respeta prefers-reduced-motion.

Se revisaron capturas de escritorio1440px y móvil390px; las tablas desplazan dentro de su panel, sin ensanchar la página. Unidades visibles NTU,m,m/s,m²,m³/s. Los colores de turbidez son estables en los gráficos; no expresan una certificación de potabilidad.
