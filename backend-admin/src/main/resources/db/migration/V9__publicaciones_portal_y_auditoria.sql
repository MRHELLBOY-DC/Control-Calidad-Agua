ALTER TABLE publicaciones
 ADD COLUMN estado VARCHAR(12) NOT NULL DEFAULT 'PUBLICADA',
 ADD COLUMN actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 ADD CONSTRAINT ck_publicacion_estado CHECK(CAST(estado AS BINARY) IN ('PUBLICADA','RETIRADA')),
 ADD INDEX idx_publicacion_estado_fecha(estado,publicado_en,id);
UPDATE publicaciones SET actualizado_en=publicado_en;
ALTER TABLE publicaciones ADD CONSTRAINT ck_publicacion_auditoria CHECK(actualizado_en>=publicado_en);
ALTER TABLE archivos ADD COLUMN publico BIT(1) NOT NULL DEFAULT b'0',
 ADD CONSTRAINT ck_archivo_publico CHECK(publico=b'0' OR cuerpo_agua_id IS NOT NULL AND gestionado=b'1');
CREATE TABLE acciones_publicacion (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 publicacion_id BIGINT NOT NULL,administrador_id BIGINT NOT NULL,
 accion VARCHAR(20) NOT NULL,fecha DATETIME(6) NOT NULL,
 estado VARCHAR(12) NOT NULL,titulo VARCHAR(200) NOT NULL,articulo TEXT,
 CONSTRAINT fk_accion_publicacion FOREIGN KEY(publicacion_id) REFERENCES publicaciones(id),
 CONSTRAINT fk_accion_publicacion_admin FOREIGN KEY(administrador_id) REFERENCES usuarios(id),
 CONSTRAINT ck_accion_publicacion CHECK(accion IN ('PUBLICAR','EDITAR','RETIRAR','REPUBLICAR')),
 CONSTRAINT ck_accion_publicacion_estado CHECK(estado IN ('PUBLICADA','RETIRADA')),
 INDEX idx_acciones_publicacion(publicacion_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
CREATE TABLE acciones_visibilidad_archivo (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 archivo_id BIGINT NOT NULL,cuerpo_id BIGINT NOT NULL,administrador_id BIGINT NOT NULL,
 publico BIT(1) NOT NULL,fecha DATETIME(6) NOT NULL,
 CONSTRAINT fk_visibilidad_actor FOREIGN KEY(administrador_id) REFERENCES usuarios(id),
 INDEX idx_visibilidad_archivo(archivo_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
-- IDs de archivo/cuerpo son snapshots de auditoria; no se borra la auditoria al retirar un archivo.
CREATE OR REPLACE VIEW muestreos_publicados AS
 SELECT m.id,m.fecha_hora,m.cuerpo_agua_id,p.id AS publicacion_id,p.titulo,p.articulo,p.publicado_en
 FROM muestreos m JOIN publicaciones p ON p.muestreo_id=m.id
 WHERE m.estado='PUBLICADO' AND p.estado='PUBLICADA';
CREATE VIEW analisis_publicados_vigentes AS
 SELECT p.id AS publicacion_id,m.id AS muestreo_id,m.cuerpo_agua_id,
 m.fecha_hora AS fecha_muestreo,p.titulo,p.articulo,p.publicado_en,p.actualizado_en,
 t.ntu,t.clasificacion,q.ancho_m,q.profundidad_media_m,q.velocidad_media_ms,q.area_transversal,q.caudal_m3s
 FROM publicaciones p JOIN muestreos m ON m.id=p.muestreo_id
 JOIN analisis_turbidez t ON t.muestreo_id=m.id JOIN analisis_caudal q ON q.muestreo_id=m.id
 WHERE p.estado='PUBLICADA' AND m.estado='PUBLICADO';
DELIMITER $$
DROP TRIGGER muestreo_validar_update$$
CREATE TRIGGER muestreo_validar_update BEFORE UPDATE ON muestreos FOR EACH ROW
BEGIN
 DECLARE v_inicio DATE; DECLARE v_fin DATE; DECLARE v_datos BOOLEAN;
 IF NEW.id<>OLD.id OR NEW.salida_id<>OLD.salida_id OR NEW.tecnico_id<>OLD.tecnico_id OR NEW.cuerpo_agua_id<>OLD.cuerpo_agua_id OR NOT(NEW.creado_en<=>OLD.creado_en) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='No se permite reasignar un muestreo'; END IF;
 SET v_datos=NOT(NEW.fecha_hora<=>OLD.fecha_hora AND CAST(NEW.observaciones AS BINARY)<=>CAST(OLD.observaciones AS BINARY));
 IF NEW.estado<>OLD.estado THEN
  IF NOT(OLD.estado IN ('BORRADOR','OBSERVADO') AND NEW.estado='PENDIENTE_REVISION'
   OR OLD.estado='PENDIENTE_REVISION' AND NEW.estado IN ('OBSERVADO','APROBADO')
   OR OLD.estado='APROBADO' AND NEW.estado='PUBLICADO'
   OR OLD.estado='PUBLICADO' AND NEW.estado='APROBADO' AND EXISTS(SELECT 1 FROM publicaciones WHERE muestreo_id=NEW.id AND estado='RETIRADA')) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Transicion de muestreo no permitida'; END IF;
  IF v_datos THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Una revision no modifica datos originales'; END IF;
 END IF;
 IF v_datos THEN
  IF OLD.estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Muestreo no editable'; END IF;
  SELECT fecha_inicio,fecha_fin INTO v_inicio,v_fin FROM salidas_campo WHERE id=NEW.salida_id;
  IF DATE(NEW.fecha_hora)<v_inicio OR DATE(NEW.fecha_hora)>v_fin THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fecha fuera del periodo de la salida'; END IF;
 END IF;
 IF NEW.estado IN ('PENDIENTE_REVISION','APROBADO') AND (NOT EXISTS(SELECT 1 FROM analisis_turbidez WHERE muestreo_id=NEW.id) OR NOT EXISTS(SELECT 1 FROM analisis_caudal WHERE muestreo_id=NEW.id)) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Ambos analisis son obligatorios'; END IF;
END$$
CREATE TRIGGER publicacion_validar_insert BEFORE INSERT ON publicaciones FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
 IF NEW.estado<>'PUBLICADA' OR v_estado<>'APROBADO' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Solo se publica un muestreo aprobado'; END IF;
 IF NOT EXISTS(SELECT 1 FROM analisis_turbidez WHERE muestreo_id=NEW.muestreo_id) OR NOT EXISTS(SELECT 1 FROM analisis_caudal WHERE muestreo_id=NEW.muestreo_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Se requieren ambos analisis'; END IF;
 IF NOT EXISTS(SELECT 1 FROM usuarios WHERE id=NEW.administrador_id AND rol='ADMINISTRADOR' AND estado='ACTIVO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Administrador activo obligatorio'; END IF;
END$$
CREATE TRIGGER publicacion_validar_update BEFORE UPDATE ON publicaciones FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 IF NEW.id<>OLD.id OR NEW.muestreo_id<>OLD.muestreo_id OR NEW.administrador_id<>OLD.administrador_id THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Identidad de publicacion inmutable'; END IF;
 IF NEW.estado<>OLD.estado THEN
  SELECT estado INTO v_estado FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
  IF NOT(OLD.estado='PUBLICADA' AND NEW.estado='RETIRADA' AND v_estado='PUBLICADO' OR OLD.estado='RETIRADA' AND NEW.estado='PUBLICADA' AND v_estado='APROBADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Transicion de publicacion invalida'; END IF;
 END IF;
END$$
CREATE TRIGGER publicacion_no_borrar BEFORE DELETE ON publicaciones FOR EACH ROW
BEGIN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Retirar publicacion; no eliminar historial'; END$$
CREATE TRIGGER accion_publicacion_no_update BEFORE UPDATE ON acciones_publicacion FOR EACH ROW
BEGIN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Auditoria de publicacion inmutable'; END$$
CREATE TRIGGER accion_publicacion_no_delete BEFORE DELETE ON acciones_publicacion FOR EACH ROW
BEGIN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Auditoria de publicacion inmutable'; END$$
CREATE TRIGGER accion_visibilidad_no_update BEFORE UPDATE ON acciones_visibilidad_archivo FOR EACH ROW
BEGIN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Auditoria de visibilidad inmutable'; END$$
CREATE TRIGGER accion_visibilidad_no_delete BEFORE DELETE ON acciones_visibilidad_archivo FOR EACH ROW
BEGIN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Auditoria de visibilidad inmutable'; END$$
DELIMITER ;
