ALTER TABLE archivos ADD COLUMN gestionado BIT(1) NOT NULL DEFAULT b'0', ADD UNIQUE KEY uk_archivo_cuerpo(id,cuerpo_agua_id);
CREATE TABLE imagenes_principales_cuerpo (
 cuerpo_id BIGINT NOT NULL PRIMARY KEY,
 archivo_id BIGINT NOT NULL UNIQUE,
 CONSTRAINT fk_principal_cuerpo FOREIGN KEY(cuerpo_id) REFERENCES cuerpos_agua(id),
 CONSTRAINT fk_principal_archivo_cuerpo FOREIGN KEY(archivo_id,cuerpo_id) REFERENCES archivos(id,cuerpo_agua_id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE operaciones_archivo (
 id VARCHAR(36) NOT NULL PRIMARY KEY,
 recurso VARCHAR(20) NOT NULL,
 recurso_id BIGINT NOT NULL,
 actor_id BIGINT NOT NULL,
 estado VARCHAR(24) NOT NULL,
 intentos INT NOT NULL DEFAULT 0,
 creado_en DATETIME(6) NOT NULL,
 actualizado_en DATETIME(6) NOT NULL,
 proximo_intento DATETIME(6) NOT NULL,
 CONSTRAINT fk_operacion_actor FOREIGN KEY(actor_id) REFERENCES usuarios(id),
 CONSTRAINT ck_operacion_recurso CHECK(recurso IN ('CUERPO_AGUA','MUESTREO')),
 CONSTRAINT ck_operacion_estado CHECK(estado IN ('CARGANDO','COMPENSAR','BORRADO_PENDIENTE','COMPLETADA','CANCELADA')),
 CONSTRAINT ck_operacion_intentos CHECK(intentos>=0),
 INDEX idx_operacion_pendiente(estado,proximo_intento,creado_en)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
