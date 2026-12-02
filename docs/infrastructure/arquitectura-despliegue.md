# Arquitectura implementada para la exposición

> Etapa HTTP anterior. El proxy actual termina TLS en443 y redirige80; ver [HTTPS vigente](ssl-tls.md) y [resultados TLS](verificacion-https.md). Los resultados HTTP siguientes se conservan como evidencia histórica.

Hay ocho servicios del proyecto existente agua-stage2-verificacion. El Compose raíz incluye infrastructure/compose.yaml, que sigue siendo la definición canónica. No se crearon proyectos frontend duplicados ni un nuevo volumen de datos. El proxy y el balanceador son **dos contenedores distintos**.

```mermaid
flowchart TB
  U[Navegador] -->|HTTP80| R[reverse-proxy Nginx]
  R -->|admin.aquacontrol.test SPA| A[frontend-admin Nginx]
  R -->|aquacontrol.test SPA| L[load-balancer Nginx]
  L --> P1[frontend-public-1 Nginx]
  L --> P2[frontend-public-2 Nginx]
  R -->|API pública o administrativa| B[backend-admin Spring Boot]
  B -->|JDBC y Flyway| M[(MySQL)]
  B -->|REST con credencial interna| F[file-service Spring Boot]
  M --> MV[(mysql_data original)]
  F --> FV[(water-files: binarios y metadatos)]
```

## Flujo público

```mermaid
sequenceDiagram
  participant C as Ciudadano
  participant R as Reverse proxy
  participant L as Load balancer
  participant P as Una SPA pública
  participant B as Backend
  participant F as File-service
  C->>R: GET / con Host aquacontrol.test
  R->>L: Solicitud con cabeceras canónicas
  L->>P: Round Robin
  P-->>C: React estático y diagnóstico de instancia
  C->>R: GET /api/public/cuerpos-agua
  R->>B: GET sin JWT
  B-->>C: Solo información pública
  C->>R: GET contenido autorizado + Range
  R->>B: Validar recurso/publicación
  B->>F: Credencial de servicio + Range
  F-->>C: 206 contenido parcial vía backend y proxy
```

Las flechas de respuesta abreviadas atraviesan los intermediarios correspondientes: los contenedores internos no se comunican directamente con el navegador.

## Flujo administrativo

```mermaid
sequenceDiagram
  participant O as Administrador o técnico
  participant R as Reverse proxy
  participant A as Frontend admin
  participant B as Backend
  participant D as MySQL
  O->>R: GET / con Host admin.aquacontrol.test
  R->>A: SPA estática
  A-->>O: React
  O->>R: POST /api/auth/login
  R->>B: Credenciales sin reintento
  B->>D: Verificar usuario/hash/estado
  B-->>O: JWT
  O->>R: Operación autorizada con Bearer
  R->>B: Preservar JWT; autorizar rol/recurso
```

## Redes y persistencia

|Red|Servicios|
|---|---|
|frontend-network|reverse-proxy, load-balancer, tres SPA, backend-admin|
|backend-network internal|backend-admin, file-service|
|database-network internal|backend-admin, mysql|

```mermaid
flowchart LR
  subgraph FN[frontend-network]
    R[reverse-proxy] --> L[load-balancer]
    L --> P1[Public1]
    L --> P2[Public2]
    R --> A[Admin]
    R --> B[Backend]
  end
  subgraph BN[backend-network internal]
    F[File-service]
  end
  subgraph DN[database-network internal]
    D[MySQL]
  end
  B --> F
  B --> D
  F --> FV[(agua-stage2-verificacion_water-files)]
  D --> DV[(agua-stage2-verificacion_mysql_data)]
```

Backend pertenece a las tres redes; las otras conexiones se limitan a las necesarias. Los dos Nginx nuevos solo están en frontend-network. Las redes antiguas sin conexiones y todos los volúmenes ajenos se conservaron.

Solo reverse-proxy publica127.0.0.1:80. Puertos internos: SPA/proxy/LB80, backend 8080, file-service 8081, MySQL 3306. El overlay compose.diagnostics.yaml permite temporalmente SPA 8091/8092/8093 y backend 18088, todos localhost; **no** publica MySQL, archivos o balanceador. No usar ese overlay como entrada normal. No se configura network_mode host.

## Conceptos

|Concepto|En AquaControl|
|---|---|
|Proxy inverso|Recibe solicitudes y las dirige según dominio/ruta; único borde|
|Balanceador|Distribuye el tráfico público entre dos réplicas|
|Servidor web|Nginx entrega HTML/JS/CSS y puede ejercer además los otros papeles|
|Microservicio|Backend o file-service con responsabilidad y datos propios|
|Contenedor|Proceso aislado creado desde una imagen; se puede reemplazar|
|Imagen Docker|Plantilla inmutable de ejecución; ambas SPA públicas comparten una|
|Volumen|Almacenamiento que persiste fuera de la capa del contenedor|

Los dos Nginx tienen responsabilidades diferentes aunque usen la misma tecnología. Dos réplicas aumentan disponibilidad del frontend público; no convierten automáticamente todo el sistema en alta disponibilidad. Proxy, balanceador, backend y MySQL siguen siendo instancias únicas.
