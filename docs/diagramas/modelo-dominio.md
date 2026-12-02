# Modelo de dominio

Los modelos de `domain` son records Java inmutables sin Spring, JPA ni Hibernate. Las relaciones entre agregados usan IDs; una salida conserva instantáneas de sus usuarios para validar roles. El adaptador consulta de nuevo los usuarios persistidos antes de asignar o registrar. La baja lógica no impide leer el historial de usuarios inactivos.

```mermaid
classDiagram
    class Usuario {
        Long id
        String nombre
        String apellido
        CorreoElectronico correo
        PasswordHash passwordHash
        Rol rol
        EstadoUsuario estado
        LocalDateTime creadoEn
        LocalDateTime actualizadoEn
        long tokenVersion
        exigirTecnicoActivo()
        exigirAdministradorActivo()
    }
    class CorreoElectronico {
        String valor
    }
    class PasswordHash {
        String valor
    }
    class Departamento {
        Long id
        String nombre
    }
    class Municipio {
        Long departamentoId
    }
    class Comunidad {
        Long municipioId
    }
    class CuerpoAgua {
        Long comunidadId
        TipoCuerpoAgua tipo
        Coordenadas coordenadas
        LocalDateTime creadoEn
        LocalDateTime actualizadoEn
    }
    class Coordenadas {
        BigDecimal latitud
        BigDecimal longitud
    }
    class PeriodoSalida {
        LocalDate inicio
        LocalDate fin
    }
    class SalidaCampo {
        Long id
        EstadoSalida estado
        long muestreosRegistrados
        editar()
        exigirEditable()
        exigirEliminable()
        validarMuestreo()
    }
    class Muestreo {
        Long tecnicoId
        Long cuerpoAguaId
        Long salidaCampoId
        EstadoMuestreo estado
        registrar()
        publicar()
    }
    class AnalisisTurbidez {
        BigDecimal ntu
        clasificacion()
    }
    class AnalisisCaudal {
        BigDecimal ancho
        BigDecimal profundidadMedia
        BigDecimal velocidadMedia
        areaTransversal()
        caudal()
    }
    class Archivo {
        String archivoExternoId
        String referenciaAlmacenamiento
        Long muestreoId
        Long cuerpoAguaId
    }
    class Publicacion {
        Long muestreoId
        Long administradorId
    }
    Usuario *-- CorreoElectronico
    Usuario *-- PasswordHash
    Municipio --> Departamento : ID
    Comunidad --> Municipio : ID
    CuerpoAgua --> Comunidad : ID
    CuerpoAgua *-- Coordenadas
    SalidaCampo *-- PeriodoSalida
    SalidaCampo --> Usuario : administrador y tecnicos
    SalidaCampo --> CuerpoAgua : IDs asignados
    Muestreo --> SalidaCampo : ID
    Muestreo --> Usuario : tecnico ID
    Muestreo --> CuerpoAgua : ID
    AnalisisTurbidez --> Muestreo : ID
    AnalisisCaudal --> Muestreo : ID
    Publicacion --> Muestreo : ID
    Archivo --> Muestreo : propietario opcional
    Archivo --> CuerpoAgua : propietario opcional
```

## Límites y reglas

- `usuarios`: identidad, correo normalizado, hash de contraseña, rol y estado. `PoliticaCorreoUnico` consulta el puerto; la restricción UNIQUE resuelve también carreras concurrentes.
- `localidades`: departamento, municipio y comunidad.
- `cuerposagua`: nombre, descripción, tipo y coordenadas válidas.
- `salidascampo`: fechas, responsable y conjuntos inmutables de técnicos/cuerpos. La cantidad de muestreos proviene de persistencia, no de una entrada del cliente. Se vuelve a verificar con bloqueo antes de modificar o eliminar.
- `muestreos`: registro para una salida, técnico y cuerpo asignados; valores y cálculos de turbidez/caudal. El ancho y la profundidad son positivos; la velocidad admite cero. Se limita la precisión de entrada para evitar redondeos silenciosos en MySQL.
- `archivos`: referencias opacas y asociaciones. No lee, escribe ni elimina bytes del servicio de archivos.
- `publicaciones`: administrador activo, título y artículo opcional. Solo una publicación por muestreo, inmutable en esta etapa. Un muestreo publicado y sus análisis no se modifican a través de los adaptadores.

Estados de salida: PROGRAMADA, EN_PROGRESO, FINALIZADA y CANCELADA. Estados de muestreo: BORRADOR, PENDIENTE_REVISION, OBSERVADO, APROBADO y PUBLICADO. El registro, corrección, envío y revisión ya tienen endpoints con JWT; publicación definitiva permanece reservada.

## Turbidez: política provisional

| Intervalo NTU | Clasificación |
| --- | --- |
| 0 <= NTU < 1 | MUY_CLARA |
| 1 <= NTU < 5 | CLARA |
| 5 <= NTU < 10 | LIGERAMENTE_TURBIA |
| 10 <= NTU <= 50 | TURBIA |
| NTU > 50 | MUY_TURBIA |

Los límites exactos son una decisión provisional del proyecto. **La clasificación de turbidez no certifica la potabilidad del agua.** Cambiar los rangos requerirá modificar la política del dominio, las pruebas y una nueva migración para la columna generada.

## Capas

```mermaid
flowchart LR
    Caso[application.usecase] --> Modelo[domain.model y valueobject]
    Servicio[application.service: orquestacion transaccional] --> Puerto[domain.port]
    Adaptador[infrastructure.persistence] -. implementa .-> Puerto
    Adaptador --> Mapper[infrastructure.mapper]
    Mapper --> Entidad[infrastructure.entity]
    Adaptador --> Repo[infrastructure.repository: Spring Data]
    Repo --> Entidad
    Mapper --> Modelo
```

El dominio es independiente de frameworks. La aplicación usa Spring para componentes y transacciones, y solo consume modelos/puertos del dominio. Infraestructura contiene mapeos JPA, implementaciones de puertos y configuración. No se expone ninguna entidad JPA desde los puertos.

La programación y consulta REST de salidas ya se autentican con JWT; ver [flujo y transiciones](salidas-campo.md). El módulo de muestreos añade registro y revisión REST; publicación permanece sin endpoints.

Los objetos de valor MedicionCaudal/MedicionTurbidez y el modelo RevisionMuestreo soportan el [flujo de revisión](flujo-muestreos.md) y su [matriz de estados](estados-muestreo.md).

## Publicaciones y visibilidad (V9)

```mermaid
erDiagram
    MUESTREOS ||--o| PUBLICACIONES : tiene
    PUBLICACIONES ||--o{ ACCIONES_PUBLICACION : conserva
    USUARIOS ||--o{ ACCIONES_PUBLICACION : administra
    CUERPOS_AGUA ||--o{ ARCHIVOS : galeria
    USUARIOS ||--o{ ACCIONES_VISIBILIDAD_ARCHIVO : autoriza
    PUBLICACIONES {
        bigint id PK
        bigint muestreo_id UK
        string estado "PUBLICADA o RETIRADA"
        datetime actualizado_en
    }
    ARCHIVOS {
        bigint id PK
        boolean publico "false por defecto"
        string archivo_externo_id "sin FK remota"
    }
```

Las acciones de visibilidad conservan el identificador de asociación como snapshot sin FK al archivo, para sobrevivir a su eliminación. Las evidencias heredan visibilidad de la publicación vigente; no se exponen con la bandera de galería. El dominio de publicaciones conserva reglas y estados, mientras reportes, dashboard y portal usan puertos de proyecciones de lectura.
