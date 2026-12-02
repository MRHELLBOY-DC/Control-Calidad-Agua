# Redes y comunicación

> Etapa anterior de seis servicios. La entrada normal actual usa ocho servicios y un solo puerto HTTP; consultar [arquitectura actual](arquitectura-despliegue.md) y [pruebas del proxy](pruebas-balanceo.md). Los puertos/comandos directos siguientes corresponden a desarrollo o diagnóstico histórico.

Se agregaron tres redes al mismo proyecto Compose, sin conectar otros proyectos Docker del equipo.

|Red|Tipo|Servicios|
|---|---|---|
|frontend-network|bridge|tres frontends, backend-admin|
|backend-network|bridge internal|backend-admin, file-service|
|database-network|bridge internal|backend-admin, mysql|

file-service conserva metadatos JSON en el mismo volumen que los binarios, por lo que no necesita MySQL ni database-network. No hay claves foráneas entre servicios. Los frontends no pertenecen a database-network ni backend-network.

```mermaid
flowchart TB
  subgraph F[frontend-network]
    A[frontend-admin] --> B[backend-admin]
    P1[frontend-public-1] --> B
    P2[frontend-public-2] --> B
  end
  subgraph S[backend-network internal]
    B -->|HTTP8081 + X-Service-Key| FS[file-service]
  end
  subgraph D[database-network internal]
    B -->|JDBC3306| DB[mysql]
  end
```

Nginx usa http://backend-admin:8080 y Java usa http://file-service:8081 y jdbc:mysql://mysql:3306/agua. 127.0.0.1 solo se usa para comprobar el propio proceso o para URLs de acceso del navegador. Cambiar el nombre de base se propaga mediante MYSQL_DATABASE.

```mermaid
sequenceDiagram
  participant Navegador
  participant SPA as Nginx del frontend
  participant API as backend-admin
  participant FS as file-service
  Navegador->>SPA: GET /api/public/.../contenido + Range
  SPA->>API: GET sin JWT ni X-Service-Key
  API->>API: Validar publicación/archivo autorizado
  API->>FS: GET content + X-Service-Key + Range
  FS-->>API: 206 contenido parcial
  API-->>SPA: 206 + Content-Range
  SPA-->>Navegador: 206 sin descarga completa
```

Los puertos locales de entrada son8091/8092/8093. El backend no requiere puerto host para que las SPA funcionen. MySQL y archivos no son accesibles directamente al host por un mapeo de puertos. La red bridge frontal permite a Docker llegar a servicios externos cuando corresponde, mientras las redes internas aíslan DB/archivos; no sustituye autenticación de servicios.

Las redes antiguas acceso-local y agua-interna se conservaron sin contenedores conectados para no borrar recursos anteriores. No forman parte de la configuración nueva. No se ejecutaron limpiezas globales de redes/volúmenes. Nombres físicos actuales: agua-stage2-verificacion_frontend-network, _backend-network y _database-network.
