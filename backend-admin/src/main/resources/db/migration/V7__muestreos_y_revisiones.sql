-- Evolucion no destructiva: los registros historicos conservan identidad y asociaciones.
ALTER TABLE muestreos DROP CHECK ck_muestreo_estado;
UPDATE muestreos SET estado='PENDIENTE_REVISION' WHERE estado='PENDIENTE';
UPDATE muestreos SET estado=UPPER(estado);
ALTER TABLE muestreos
 ADD CONSTRAINT ck_muestreo_estado CHECK(CAST(estado AS BINARY) IN ('BORRADOR','PENDIENTE_REVISION','OBSERVADO','APROBADO','PUBLICADO')),
 ADD COLUMN creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 ADD COLUMN actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
 ADD CONSTRAINT ck_muestreo_auditoria CHECK(actualizado_en>=creado_en),
 ADD INDEX idx_muestreo_tecnico_fecha(tecnico_id,fecha_hora,id),
 ADD INDEX idx_muestreo_salida_fecha(salida_id,fecha_hora,id);
ALTER TABLE analisis_turbidez ADD INDEX idx_turbidez_clasificacion(clasificacion,muestreo_id);
CREATE TABLE revisiones_muestreo (
 id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,
 muestreo_id BIGINT NOT NULL,
 responsable_id BIGINT NOT NULL,
 estado_anterior VARCHAR(20) NOT NULL,
 estado_nuevo VARCHAR(20) NOT NULL,
 motivo VARCHAR(2000),
 fecha DATETIME(6) NOT NULL,
 CONSTRAINT fk_revision_muestreo FOREIGN KEY(muestreo_id) REFERENCES muestreos(id),
 CONSTRAINT fk_revision_responsable FOREIGN KEY(responsable_id) REFERENCES usuarios(id),
 CONSTRAINT ck_revision_transicion CHECK(
  estado_anterior IN ('BORRADOR','OBSERVADO') AND estado_nuevo='PENDIENTE_REVISION'
  OR estado_anterior='PENDIENTE_REVISION' AND estado_nuevo IN ('OBSERVADO','APROBADO')),
 CONSTRAINT ck_revision_motivo CHECK(estado_nuevo<>'OBSERVADO' OR motivo IS NOT NULL AND CHAR_LENGTH(TRIM(motivo))>0),
 INDEX idx_revision_muestreo(muestreo_id,id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

DELIMITER $$
DROP TRIGGER muestreo_bloquear_salida$$
CREATE TRIGGER muestreo_bloquear_salida BEFORE INSERT ON muestreos FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20); DECLARE v_inicio DATE; DECLARE v_fin DATE;
 SELECT estado,fecha_inicio,fecha_fin INTO v_estado,v_inicio,v_fin FROM salidas_campo WHERE id=NEW.salida_id FOR UPDATE;
 IF v_estado IN ('CANCELADA','FINALIZADA') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida cerrada: no admite nuevos muestreos'; END IF;
 IF NEW.estado<>'BORRADOR' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Un muestreo nuevo debe ser BORRADOR'; END IF;
 IF DATE(NEW.fecha_hora)<v_inicio OR DATE(NEW.fecha_hora)>v_fin THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fecha fuera del periodo de la salida'; END IF;
 IF NOT EXISTS(SELECT 1 FROM usuarios WHERE id=NEW.tecnico_id AND rol='TECNICO' AND estado='ACTIVO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Se requiere tecnico activo'; END IF;
END$$
CREATE TRIGGER muestreo_validar_update BEFORE UPDATE ON muestreos FOR EACH ROW
BEGIN
 DECLARE v_inicio DATE; DECLARE v_fin DATE; DECLARE v_datos BOOLEAN;
 IF NEW.id<>OLD.id OR NEW.salida_id<>OLD.salida_id OR NEW.tecnico_id<>OLD.tecnico_id OR NEW.cuerpo_agua_id<>OLD.cuerpo_agua_id OR NOT(NEW.creado_en<=>OLD.creado_en) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='No se permite reasignar un muestreo'; END IF;
 SET v_datos=NOT(NEW.fecha_hora<=>OLD.fecha_hora AND CAST(NEW.observaciones AS BINARY)<=>CAST(OLD.observaciones AS BINARY));
 IF NEW.estado<>OLD.estado THEN
  IF NOT(OLD.estado IN ('BORRADOR','OBSERVADO') AND NEW.estado='PENDIENTE_REVISION'
   OR OLD.estado='PENDIENTE_REVISION' AND NEW.estado IN ('OBSERVADO','APROBADO')
   OR OLD.estado='APROBADO' AND NEW.estado='PUBLICADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Transicion de muestreo no permitida'; END IF;
  IF v_datos THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Una revision no modifica datos originales'; END IF;
 END IF;
 IF v_datos THEN
  IF OLD.estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Muestreo no editable'; END IF;
  SELECT fecha_inicio,fecha_fin INTO v_inicio,v_fin FROM salidas_campo WHERE id=NEW.salida_id;
  IF DATE(NEW.fecha_hora)<v_inicio OR DATE(NEW.fecha_hora)>v_fin THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Fecha fuera del periodo de la salida'; END IF;
 END IF;
 IF NEW.estado IN ('PENDIENTE_REVISION','APROBADO') AND (NOT EXISTS(SELECT 1 FROM analisis_turbidez WHERE muestreo_id=NEW.id) OR NOT EXISTS(SELECT 1 FROM analisis_caudal WHERE muestreo_id=NEW.id)) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Ambos analisis son obligatorios'; END IF;
END$$
CREATE TRIGGER revision_validar_insert BEFORE INSERT ON revisiones_muestreo FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20); DECLARE v_tecnico BIGINT;
 SELECT estado,tecnico_id INTO v_estado,v_tecnico FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
 IF v_estado<>NEW.estado_nuevo THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Revision no corresponde al estado actual'; END IF;
 IF NOT EXISTS(SELECT 1 FROM usuarios WHERE id=NEW.responsable_id AND estado='ACTIVO' AND (NEW.estado_nuevo='PENDIENTE_REVISION' AND rol='TECNICO' AND id=v_tecnico OR NEW.estado_nuevo IN ('OBSERVADO','APROBADO') AND rol='ADMINISTRADOR')) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Responsable de revision no autorizado'; END IF;
END$$
CREATE TRIGGER revision_inmutable_update BEFORE UPDATE ON revisiones_muestreo FOR EACH ROW
BEGIN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Historial de revisiones inmutable'; END$$
CREATE TRIGGER revision_inmutable_delete BEFORE DELETE ON revisiones_muestreo FOR EACH ROW
BEGIN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Historial de revisiones inmutable'; END$$
CREATE TRIGGER turbidez_editable_insert BEFORE INSERT ON analisis_turbidez FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
 IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Analisis de muestreo no editable'; END IF;
END$$
CREATE TRIGGER turbidez_editable_update BEFORE UPDATE ON analisis_turbidez FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
 IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Analisis de muestreo no editable'; END IF;
 IF NEW.id<>OLD.id OR NEW.muestreo_id<>OLD.muestreo_id THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='No se permite reasignar analisis'; END IF;
END$$
CREATE TRIGGER turbidez_editable_delete BEFORE DELETE ON analisis_turbidez FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM muestreos WHERE id=OLD.muestreo_id FOR UPDATE;
 IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Analisis de muestreo no editable'; END IF;
END$$
CREATE TRIGGER caudal_editable_insert BEFORE INSERT ON analisis_caudal FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
 IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Analisis de muestreo no editable'; END IF;
END$$
CREATE TRIGGER caudal_editable_update BEFORE UPDATE ON analisis_caudal FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
 IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Analisis de muestreo no editable'; END IF;
 IF NEW.id<>OLD.id OR NEW.muestreo_id<>OLD.muestreo_id THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='No se permite reasignar analisis'; END IF;
END$$
CREATE TRIGGER caudal_editable_delete BEFORE DELETE ON analisis_caudal FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM muestreos WHERE id=OLD.muestreo_id FOR UPDATE;
 IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Analisis de muestreo no editable'; END IF;
END$$
CREATE TRIGGER archivo_muestreo_editable_insert BEFORE INSERT ON archivos FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 IF NEW.muestreo_id IS NOT NULL THEN
  SELECT estado INTO v_estado FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
  IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Referencias de muestreo no editable'; END IF;
 END IF;
END$$
CREATE TRIGGER archivo_muestreo_editable_update BEFORE UPDATE ON archivos FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 IF NOT(NEW.muestreo_id<=>OLD.muestreo_id) OR NOT(NEW.cuerpo_agua_id<=>OLD.cuerpo_agua_id) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='No se permite reasignar archivo'; END IF;
 IF NEW.muestreo_id IS NOT NULL THEN
  SELECT estado INTO v_estado FROM muestreos WHERE id=NEW.muestreo_id FOR UPDATE;
  IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Referencias de muestreo no editable'; END IF;
 END IF;
END$$
CREATE TRIGGER archivo_muestreo_editable_delete BEFORE DELETE ON archivos FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 IF OLD.muestreo_id IS NOT NULL THEN
  SELECT estado INTO v_estado FROM muestreos WHERE id=OLD.muestreo_id FOR UPDATE;
  IF v_estado NOT IN ('BORRADOR','OBSERVADO') THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Referencias de muestreo no editable'; END IF;
 END IF;
END$$
DELIMITER ;
