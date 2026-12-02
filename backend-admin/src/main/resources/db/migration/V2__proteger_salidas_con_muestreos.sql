-- MySQL: Flyway reconoce DELIMITER. Los bloqueos se mantienen hasta el fin de la transaccion.
DELIMITER $$
CREATE TRIGGER salida_no_editar_con_muestreos BEFORE UPDATE ON salidas_campo FOR EACH ROW
BEGIN
 IF EXISTS(SELECT 1 FROM muestreos WHERE salida_id=OLD.id) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: edicion prohibida';
 END IF;
END$$
CREATE TRIGGER salida_no_eliminar_con_muestreos BEFORE DELETE ON salidas_campo FOR EACH ROW
BEGIN
 IF EXISTS(SELECT 1 FROM muestreos WHERE salida_id=OLD.id) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: eliminacion prohibida';
 END IF;
END$$
CREATE TRIGGER muestreo_bloquear_salida BEFORE INSERT ON muestreos FOR EACH ROW
BEGIN
 DECLARE v_estado VARCHAR(20);
 SELECT estado INTO v_estado FROM salidas_campo WHERE id=NEW.salida_id FOR UPDATE;
 IF v_estado='CANCELADA' THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida cancelada'; END IF;
 IF NOT EXISTS(SELECT 1 FROM usuarios WHERE id=NEW.tecnico_id AND rol='TECNICO' AND estado='ACTIVO') THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Se requiere tecnico activo';
 END IF;
END$$
CREATE TRIGGER tecnicos_inmutables_insert BEFORE INSERT ON salida_tecnicos FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 SELECT id INTO v_id FROM salidas_campo WHERE id=NEW.salida_id FOR UPDATE;
 IF EXISTS(SELECT 1 FROM muestreos WHERE salida_id=NEW.salida_id) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
CREATE TRIGGER tecnicos_inmutables_delete BEFORE DELETE ON salida_tecnicos FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 SELECT id INTO v_id FROM salidas_campo WHERE id=OLD.salida_id FOR UPDATE;
 IF EXISTS(SELECT 1 FROM muestreos WHERE salida_id=OLD.salida_id) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
CREATE TRIGGER tecnicos_inmutables_update BEFORE UPDATE ON salida_tecnicos FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 SELECT id INTO v_id FROM salidas_campo WHERE id=OLD.salida_id FOR UPDATE;
 IF EXISTS(SELECT 1 FROM muestreos WHERE salida_id=OLD.salida_id OR salida_id=NEW.salida_id) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
CREATE TRIGGER cuerpos_inmutables_insert BEFORE INSERT ON salida_cuerpos_agua FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 SELECT id INTO v_id FROM salidas_campo WHERE id=NEW.salida_id FOR UPDATE;
 IF EXISTS(SELECT 1 FROM muestreos WHERE salida_id=NEW.salida_id) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
CREATE TRIGGER cuerpos_inmutables_delete BEFORE DELETE ON salida_cuerpos_agua FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 SELECT id INTO v_id FROM salidas_campo WHERE id=OLD.salida_id FOR UPDATE;
 IF EXISTS(SELECT 1 FROM muestreos WHERE salida_id=OLD.salida_id) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
CREATE TRIGGER cuerpos_inmutables_update BEFORE UPDATE ON salida_cuerpos_agua FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 SELECT id INTO v_id FROM salidas_campo WHERE id=OLD.salida_id FOR UPDATE;
 IF EXISTS(SELECT 1 FROM muestreos WHERE salida_id=OLD.salida_id OR salida_id=NEW.salida_id) THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
DELIMITER ;
