# Análisis de agua: dominio y persistencia

## Turbidez

Medida en NTU con BigDecimal, no negativa y obligatoria si existe el análisis. Se reutiliza ClasificacionTurbidez.desde del dominio:

| NTU | Clasificación |
|---|---|
| [0,1) | MUY_CLARA |
| [1,5) | CLARA |
| [5,10) | LIGERAMENTE_TURBIA |
| [10,50] | TURBIA |
| >50 | MUY_TURBIA |

Los límites son una interpretación provisional del enunciado. **La turbidez por sí sola no determina ni certifica la potabilidad del agua.** No se implementan pH, oxígeno disuelto ni temperatura.

## Caudal y precisión

Entradas: ancho (m), profundidad media (m), velocidad media (m/s). Ancho y profundidad > 0; velocidad >= 0. Todas son obligatorias cuando se proporciona el análisis.

A = ancho × profundidad media, en m². Q = A × velocidad media, en m³/s.

Ejemplo: 5 × 1.5 = 7.5 m²; 7.5 × 0.8 = 6 m³/s. Velocidad cero produce caudal cero y es válida.

Se conservan los tipos SQL y fórmulas existentes. NTU DECIMAL(18,6), medidas de caudal DECIMAL(12,6), área DECIMAL(24,12), caudal DECIMAL(36,18). Entradas con más de 6 decimales significativos o demasiados enteros se rechazan; no se redondean silenciosamente. Ceros decimales sobrantes no alteran la precisión significativa. Los productos BigDecimal son exactos, sin MathContext ni redondeo intermedio; como máximo 12 decimales de área y 18 de caudal. No se usa double para los cálculos. Cualquier redondeo de presentación posterior deberá ser explícito y no reemplazar estos valores.

MedicionTurbidez y MedicionCaudal son objetos de valor. Los modelos existentes AnalisisTurbidez y AnalisisCaudal delegan sus invariantes/cálculos a ellos; no se crean entidades de análisis duplicadas. MySQL conserva las columnas derivadas generadas y la API devuelve cálculos del dominio. Los campos derivados del cliente se ignoran.

## Arquitectura y transacciones

Se amplía RegistrarMuestreoService existente para implementar los ocho contratos de casos de uso requeridos, manteniendo RegistrarMuestreo para los consumidores internos anteriores. No se añade otro coordinador con reglas duplicadas. Muestreo, análisis, filtros, estados y revisiones son Java puro. Aplicación consume puertos; adaptadores JPA, DTO y controladores permanecen en infraestructura.

El agregado conserva identidad de salida, cuerpo y técnico. Las fechas y observaciones pueden corregirse en BORRADOR/OBSERVADO. Los análisis son opcionales como unidades completas en borrador; no se persisten filas con medidas parciales nulas. PUT omite/null elimina ese análisis, y la revisión exige ambos.

Registrar/editar sincroniza muestreo, análisis y referencias en una transacción. Enviar/revisar sincroniza estado e historial en otra transacción. Se bloquea primero la salida y después el muestreo. La inserción bloquea la misma salida que su edición/eliminación, y sus guardas usan conteos actuales con bloqueo para evitar snapshots anteriores de REPEATABLE READ. El muestreo se vuelve a cargar mediante SELECT FOR UPDATE nativo, descartando primero su instancia previa del contexto JPA, antes de decidir una transición, evitando reutilizar un estado cargado previamente en el contexto JPA. Los adaptadores de análisis y archivos comprueban el estado editable bajo bloqueo.

Las páginas usan relaciones a uno y EXISTS para clasificación, sin fetch joins de colecciones. Análisis, archivos y revisiones se recuperan por lotes. Se preserva el conteo y se añade ID al orden para desempatar. El acceso del técnico se limita por técnico autenticado tanto en consulta como en dominio.

## Migración V7

V1–V6 permanecen intactas. V7 convierte PENDIENTE a PENDIENTE_REVISION y conserva BORRADOR/OBSERVADO/PUBLICADO; añade APROBADO, auditoría, índices y revisiones_muestreo. La auditoría de filas históricas sin fecha de creación usa el instante de migración; no se inventa un historial de revisores previo.

Revisiones registra envíos y decisiones administrativas con actor, fecha, estados y motivo. Sus filas son inmutables. El motivo se almacena separado de observaciones del técnico. La tabla referencia usuarios y muestreos del mismo backend; no comparte FK con file-service.

Los triggers existentes de salidas permanecen. Se refuerza inserción de muestreos con periodo/estado inicial; se añaden guardas de transiciones, identidad y edición de medidas/referencias. Las nuevas comprobaciones de fecha se aplican a registros nuevos o fechas corregidas, sin reescribir fechas históricas de registros anteriores. Las reglas de autorización y la inserción transaccional del historial se coordinan desde los casos de uso; no se presenta una cuenta SQL de escritura como una API autorizada.

Se corrigió un problema observado al probar 23:59:59.999999 desde Windows: el mapeo anterior mediante Timestamp y calendario UTC desplazaba un LocalDateTime sin zona al día siguiente. Muestreo.fechaHora y las nuevas fechas de auditoría/revisión usan JDBC directo LocalDateTime, conservando literalmente DATETIME(6). No se cambió globalmente el mapeo de los otros módulos ni se desplazaron masivamente datos existentes. Los valores de muestreo históricos almacenados en SQL siguen siendo la referencia, sin asumir una zona de origen desconocida.

El alias Java obsoleto PENDIENTE mantiene usos internos por nombre de campo; no se acepta como estado JSON ni se añade un sexto valor. El método interno de publicación anterior ahora exige APROBADO mediante la regla del dominio; no se añade un caso de publicación ni un endpoint nuevo. Su prueba de regresión recorre antes envío y aprobación.

## Decisiones de alcance

Se permite corregir registros existentes tras cerrar una salida para completar la revisión; el cierre solo impide crear nuevos muestreos. No se permite cambiar de salida/cuerpo/técnico al editar. No hay borrado de muestreos ni interfaces frontend, almacenamiento físico, publicación definitiva o portal público. Las referencias multimedia no se descargan ni verifican contra almacenamiento todavía.
