-- Compatibilidad: no se recrean tablas ni se eliminan asignaciones o muestreos.
DROP TRIGGER salida_no_editar_con_muestreos;
ALTER TABLE salidas_campo DROP CHECK ck_salida_estado;
UPDATE salidas_campo SET estado='EN_PROGRESO' WHERE estado='EN_CURSO';
UPDATE salidas_campo SET estado=UPPER(estado);
ALTER TABLE salidas_campo
 ADD CONSTRAINT ck_salida_estado CHECK(CAST(estado AS BINARY) IN ('PROGRAMADA','EN_PROGRESO','FINALIZADA','CANCELADA')),
 ADD COLUMN creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 ADD COLUMN actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
 ADD CONSTRAINT ck_salida_auditoria CHECK(actualizado_en >= creado_en),
 ADD INDEX idx_salida_estado_inicio(estado,fecha_inicio,id);

DELIMITER $$
CREATE TRIGGER salida_no_editar_con_muestreos BEFORE UPDATE ON salidas_campo FOR EACH ROW
BEGIN
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE v_cambia_plan BOOLEAN;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SET v_cambia_plan=NOT (NEW.id <=> OLD.id AND CAST(NEW.descripcion AS BINARY) <=> CAST(OLD.descripcion AS BINARY)
   AND NEW.fecha_inicio <=> OLD.fecha_inicio AND NEW.fecha_fin <=> OLD.fecha_fin
   AND NEW.administrador_id <=> OLD.administrador_id AND CAST(NEW.rol_administrador AS BINARY) <=> CAST(OLD.rol_administrador AS BINARY)
   AND NEW.creado_en <=> OLD.creado_en);
 IF NEW.estado <> OLD.estado AND NOT (
   OLD.estado='PROGRAMADA' AND NEW.estado IN ('EN_PROGRESO','CANCELADA')
   OR OLD.estado='EN_PROGRESO' AND NEW.estado IN ('FINALIZADA','CANCELADA')
 ) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Transicion de estado no permitida';
 END IF;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=OLD.id LIMIT 1 FOR UPDATE;
 IF v_cambia_plan AND (v_muestreo IS NOT NULL OR OLD.estado IN ('FINALIZADA','CANCELADA')) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos o cerrada: programacion inmutable';
 END IF;
END$$
DROP TRIGGER muestreo_bloquear_salida$$
CREATE TRIGGER muestreo_bloquear_salida BEFORE INSERT ON muestreos FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM salidas_campo WHERE id=NEW.salida_id FOR UPDATE;
 IF v_estado IN ('CANCELADA','FINALIZADA') THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida cerrada: no admite nuevos muestreos';
 END IF;
 IF NOT EXISTS(SELECT 1 FROM usuarios WHERE id=NEW.tecnico_id AND rol='TECNICO' AND estado='ACTIVO') THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Se requiere tecnico activo';
 END IF;
END$$
DELIMITER ;
