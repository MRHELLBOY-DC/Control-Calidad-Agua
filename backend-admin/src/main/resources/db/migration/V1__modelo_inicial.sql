CREATE TABLE usuarios (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 nombre VARCHAR(100) NOT NULL,
 apellido VARCHAR(100) NOT NULL,
 correo VARCHAR(254) NOT NULL,
 password_hash VARCHAR(255) NOT NULL,
 rol VARCHAR(20) NOT NULL,
 estado VARCHAR(15) NOT NULL,
 creado_en DATETIME(6) NOT NULL,
 actualizado_en DATETIME(6) NOT NULL,
 CONSTRAINT uk_usuario_correo UNIQUE(correo),
 CONSTRAINT uk_usuario_id_rol UNIQUE(id,rol),
 CONSTRAINT ck_usuario_rol CHECK(rol IN ('ADMINISTRADOR','TECNICO')),
 CONSTRAINT ck_usuario_estado CHECK(estado IN ('ACTIVO','INACTIVO')),
 CONSTRAINT ck_usuario_fechas CHECK(actualizado_en >= creado_en),
 CONSTRAINT ck_usuario_hash CHECK(password_hash LIKE 'pbkdf2-sha256$600000$%')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE departamentos (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 nombre VARCHAR(150) NOT NULL,
 CONSTRAINT uk_departamento_nombre UNIQUE(nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE municipios (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 nombre VARCHAR(150) NOT NULL,
 departamento_id BIGINT NOT NULL,
 CONSTRAINT fk_municipio_departamento FOREIGN KEY(departamento_id) REFERENCES departamentos(id),
 CONSTRAINT uk_municipio_nombre UNIQUE(departamento_id,nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE comunidades (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 nombre VARCHAR(150) NOT NULL,
 municipio_id BIGINT NOT NULL,
 CONSTRAINT fk_comunidad_municipio FOREIGN KEY(municipio_id) REFERENCES municipios(id),
 CONSTRAINT uk_comunidad_nombre UNIQUE(municipio_id,nombre)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE cuerpos_agua (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 nombre VARCHAR(150) NOT NULL,
 descripcion VARCHAR(2000) NOT NULL,
 tipo VARCHAR(15) NOT NULL,
 latitud DECIMAL(10,7) NOT NULL,
 longitud DECIMAL(10,7) NOT NULL,
 comunidad_id BIGINT NOT NULL,
 CONSTRAINT fk_cuerpo_comunidad FOREIGN KEY(comunidad_id) REFERENCES comunidades(id),
 CONSTRAINT ck_cuerpo_tipo CHECK(tipo IN ('RIO','ARROYO','LAGO','HUMEDAL')),
 CONSTRAINT ck_latitud CHECK(latitud BETWEEN -90 AND 90),
 CONSTRAINT ck_longitud CHECK(longitud BETWEEN -180 AND 180),
 INDEX idx_cuerpo_comunidad_tipo(comunidad_id,tipo)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE salidas_campo (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 descripcion VARCHAR(2000) NOT NULL,
 fecha_inicio DATE NOT NULL,
 fecha_fin DATE NOT NULL,
 estado VARCHAR(20) NOT NULL,
 administrador_id BIGINT NOT NULL,
 rol_administrador VARCHAR(20) NOT NULL DEFAULT 'ADMINISTRADOR',
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT ck_salida_fechas CHECK(fecha_fin >= fecha_inicio),
 CONSTRAINT ck_salida_estado CHECK(estado IN ('PROGRAMADA','EN_CURSO','FINALIZADA','CANCELADA')),
 CONSTRAINT ck_salida_admin CHECK(rol_administrador='ADMINISTRADOR'),
 CONSTRAINT fk_salida_admin FOREIGN KEY(administrador_id,rol_administrador) REFERENCES usuarios(id,rol),
 INDEX idx_salida_fechas(fecha_inicio,fecha_fin)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE salida_tecnicos (
 salida_id BIGINT NOT NULL,
 tecnico_id BIGINT NOT NULL,
 rol_tecnico VARCHAR(20) NOT NULL DEFAULT 'TECNICO',
 PRIMARY KEY(salida_id,tecnico_id),
 CONSTRAINT ck_asignacion_tecnico CHECK(rol_tecnico='TECNICO'),
 CONSTRAINT fk_asignacion_salida FOREIGN KEY(salida_id) REFERENCES salidas_campo(id),
 CONSTRAINT fk_asignacion_tecnico FOREIGN KEY(tecnico_id,rol_tecnico) REFERENCES usuarios(id,rol)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE salida_cuerpos_agua (
 salida_id BIGINT NOT NULL,
 cuerpo_agua_id BIGINT NOT NULL,
 PRIMARY KEY(salida_id,cuerpo_agua_id),
 CONSTRAINT fk_salida_cuerpo_salida FOREIGN KEY(salida_id) REFERENCES salidas_campo(id),
 CONSTRAINT fk_salida_cuerpo_cuerpo FOREIGN KEY(cuerpo_agua_id) REFERENCES cuerpos_agua(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE muestreos (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 fecha_hora DATETIME(6) NOT NULL,
 observaciones VARCHAR(2000),
 tecnico_id BIGINT NOT NULL,
 cuerpo_agua_id BIGINT NOT NULL,
 salida_id BIGINT NOT NULL,
 estado VARCHAR(20) NOT NULL,
 version BIGINT NOT NULL DEFAULT 0,
 CONSTRAINT fk_muestreo_tecnico FOREIGN KEY(tecnico_id) REFERENCES usuarios(id),
 CONSTRAINT fk_muestreo_cuerpo FOREIGN KEY(cuerpo_agua_id) REFERENCES cuerpos_agua(id),
 CONSTRAINT fk_muestreo_salida FOREIGN KEY(salida_id) REFERENCES salidas_campo(id),
 CONSTRAINT fk_muestreo_asignacion FOREIGN KEY(salida_id,tecnico_id) REFERENCES salida_tecnicos(salida_id,tecnico_id),
 CONSTRAINT fk_muestreo_cuerpo_asignado FOREIGN KEY(salida_id,cuerpo_agua_id) REFERENCES salida_cuerpos_agua(salida_id,cuerpo_agua_id),
 CONSTRAINT ck_muestreo_estado CHECK(estado IN ('BORRADOR','PENDIENTE','OBSERVADO','PUBLICADO')),
 INDEX idx_muestreo_publico(estado,fecha_hora,id),
 INDEX idx_muestreo_historial(cuerpo_agua_id,fecha_hora)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE analisis_turbidez (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 muestreo_id BIGINT NOT NULL,
 ntu DECIMAL(18,6) NOT NULL,
 clasificacion VARCHAR(25) GENERATED ALWAYS AS (
  CASE WHEN ntu < 1 THEN 'MUY_CLARA' WHEN ntu < 5 THEN 'CLARA'
       WHEN ntu < 10 THEN 'LIGERAMENTE_TURBIA' WHEN ntu <= 50 THEN 'TURBIA'
       ELSE 'MUY_TURBIA' END
 ) STORED,
 CONSTRAINT uk_turbidez_muestreo UNIQUE(muestreo_id),
 CONSTRAINT fk_turbidez_muestreo FOREIGN KEY(muestreo_id) REFERENCES muestreos(id),
 CONSTRAINT ck_turbidez_ntu CHECK(ntu >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE analisis_caudal (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 muestreo_id BIGINT NOT NULL,
 ancho_m DECIMAL(12,6) NOT NULL,
 profundidad_media_m DECIMAL(12,6) NOT NULL,
 velocidad_media_ms DECIMAL(12,6) NOT NULL,
 area_transversal DECIMAL(24,12) GENERATED ALWAYS AS (ancho_m * profundidad_media_m) STORED,
 caudal_m3s DECIMAL(36,18) GENERATED ALWAYS AS (ancho_m * profundidad_media_m * velocidad_media_ms) STORED,
 CONSTRAINT uk_caudal_muestreo UNIQUE(muestreo_id),
 CONSTRAINT fk_caudal_muestreo FOREIGN KEY(muestreo_id) REFERENCES muestreos(id),
 CONSTRAINT ck_caudal_dimensiones CHECK(ancho_m > 0 AND profundidad_media_m > 0 AND velocidad_media_ms >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE archivos (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 archivo_externo_id VARCHAR(128) NOT NULL,
 nombre_original VARCHAR(255) NOT NULL,
 tipo_mime VARCHAR(127) NOT NULL,
 tamano BIGINT NOT NULL,
 referencia_almacenamiento VARCHAR(512) NOT NULL,
 registrado_en DATETIME(6) NOT NULL,
 muestreo_id BIGINT,
 cuerpo_agua_id BIGINT,
 CONSTRAINT uk_archivo_externo UNIQUE(archivo_externo_id),
 CONSTRAINT ck_archivo_tamano CHECK(tamano >= 0),
 CONSTRAINT ck_archivo_propietario CHECK((muestreo_id IS NULL) <> (cuerpo_agua_id IS NULL)),
 CONSTRAINT fk_archivo_muestreo FOREIGN KEY(muestreo_id) REFERENCES muestreos(id),
 CONSTRAINT fk_archivo_cuerpo FOREIGN KEY(cuerpo_agua_id) REFERENCES cuerpos_agua(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE publicaciones (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 muestreo_id BIGINT NOT NULL,
 titulo VARCHAR(200) NOT NULL,
 articulo TEXT,
 administrador_id BIGINT NOT NULL,
 rol_administrador VARCHAR(20) NOT NULL DEFAULT 'ADMINISTRADOR',
 publicado_en DATETIME(6) NOT NULL,
 CONSTRAINT uk_publicacion_muestreo UNIQUE(muestreo_id),
 CONSTRAINT ck_publicacion_admin CHECK(rol_administrador='ADMINISTRADOR'),
 CONSTRAINT fk_publicacion_muestreo FOREIGN KEY(muestreo_id) REFERENCES muestreos(id),
 CONSTRAINT fk_publicacion_admin FOREIGN KEY(administrador_id,rol_administrador) REFERENCES usuarios(id,rol),
 INDEX idx_publicacion_fecha(publicado_en)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- Esta vista sirve como contrato SQL de lectura. El puerto publico aplica el mismo filtro.
CREATE VIEW muestreos_publicados AS
 SELECT m.id,m.fecha_hora,m.observaciones,m.tecnico_id,m.cuerpo_agua_id,m.salida_id,
        p.id AS publicacion_id,p.titulo,p.articulo,p.publicado_en
 FROM muestreos m JOIN publicaciones p ON p.muestreo_id=m.id
 WHERE m.estado='PUBLICADO';
