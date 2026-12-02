# ADR 0002: dominio y persistencia inicial

Estado: implementado. Amplía ADR 0001; sus exclusiones de persistencia solo describen la etapa anterior.

Se conserva el monorepo y Spring Boot 4.2.0. Se separan records de dominio y entidades JPA, conectados mediante puertos, adaptadores y mappers por módulo. Se añaden únicamente Spring Data JPA, MySQL Connector, el starter Flyway y su soporte MySQL. JUnit se fija en 5.14.5 para satisfacer el requisito; la integración arranca Spring programáticamente por incompatibilidad de SpringExtension 7.1 con JUnit 5.

Flyway define el esquema y Hibernate lo valida. Las relaciones entre agregados usan IDs en el dominio. Las escrituras coordinadas se realizan en transacciones y los bloqueos sobre salida/muestreo protegen los casos de uso concurrentes. Las claves compuestas y los triggers refuerzan las asignaciones y la inmutabilidad de salidas en SQL.

Los cálculos y la clasificación son derivados, sin valores arbitrarios aceptados del cliente. Se reproducen en columnas generadas. Los rangos NTU son provisionales y no certifican potabilidad.

Los análisis 1:1 pueden faltar temporalmente durante el registro; para publicar se requieren ambos. Los responsables son administradores activos, y las asignaciones nuevas y muestreos requieren técnicos activos. Se conserva el historial tras una baja. Los artículos independientes y las revisiones/versiones de publicaciones se posponen.

El modelo Archivo del backend es una referencia con metadatos y propietario exclusivo. No implementa almacenamiento físico ni introduce relaciones entre bases de servicios. El frontend, file-service, Nginx y los workflows existentes permanecen sin cambios.

Detalles y consecuencias: [base de datos](../arquitectura/base-de-datos.md), [ER](../diagramas/modelo-er.md) y [dominio](../diagramas/modelo-dominio.md).
