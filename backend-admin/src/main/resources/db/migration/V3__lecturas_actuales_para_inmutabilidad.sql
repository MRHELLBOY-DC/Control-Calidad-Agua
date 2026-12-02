-- Lecturas actuales bajo REPEATABLE READ; mantiene el bloqueo hasta finalizar la transaccion.
DELIMITER $$
DROP TRIGGER salida_no_editar_con_muestreos$$
CREATE TRIGGER salida_no_editar_con_muestreos BEFORE UPDATE ON salidas_campo FOR EACH ROW
BEGIN
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=OLD.id LIMIT 1 FOR UPDATE;
 IF v_muestreo IS NOT NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: edicion prohibida';
 END IF;
END$$
DROP TRIGGER salida_no_eliminar_con_muestreos$$
CREATE TRIGGER salida_no_eliminar_con_muestreos BEFORE DELETE ON salidas_campo FOR EACH ROW
BEGIN
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=OLD.id LIMIT 1 FOR UPDATE;
 IF v_muestreo IS NOT NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: eliminacion prohibida';
 END IF;
END$$
DROP TRIGGER tecnicos_inmutables_insert$$
CREATE TRIGGER tecnicos_inmutables_insert BEFORE INSERT ON salida_tecnicos FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SELECT id INTO v_id FROM salidas_campo WHERE id=NEW.salida_id FOR UPDATE;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=NEW.salida_id LIMIT 1 FOR UPDATE;
 IF v_muestreo IS NOT NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
DROP TRIGGER tecnicos_inmutables_delete$$
CREATE TRIGGER tecnicos_inmutables_delete BEFORE DELETE ON salida_tecnicos FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SELECT id INTO v_id FROM salidas_campo WHERE id=OLD.salida_id FOR UPDATE;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=OLD.salida_id LIMIT 1 FOR UPDATE;
 IF v_muestreo IS NOT NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
DROP TRIGGER tecnicos_inmutables_update$$
CREATE TRIGGER tecnicos_inmutables_update BEFORE UPDATE ON salida_tecnicos FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SELECT id INTO v_id FROM salidas_campo WHERE id=OLD.salida_id FOR UPDATE;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=OLD.salida_id OR salida_id=NEW.salida_id LIMIT 1 FOR UPDATE;
 IF v_muestreo IS NOT NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
DROP TRIGGER cuerpos_inmutables_insert$$
CREATE TRIGGER cuerpos_inmutables_insert BEFORE INSERT ON salida_cuerpos_agua FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SELECT id INTO v_id FROM salidas_campo WHERE id=NEW.salida_id FOR UPDATE;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=NEW.salida_id LIMIT 1 FOR UPDATE;
 IF v_muestreo IS NOT NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
DROP TRIGGER cuerpos_inmutables_delete$$
CREATE TRIGGER cuerpos_inmutables_delete BEFORE DELETE ON salida_cuerpos_agua FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SELECT id INTO v_id FROM salidas_campo WHERE id=OLD.salida_id FOR UPDATE;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=OLD.salida_id LIMIT 1 FOR UPDATE;
 IF v_muestreo IS NOT NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
DROP TRIGGER cuerpos_inmutables_update$$
CREATE TRIGGER cuerpos_inmutables_update BEFORE UPDATE ON salida_cuerpos_agua FOR EACH ROW
BEGIN
 DECLARE v_id BIGINT;
 DECLARE v_muestreo BIGINT DEFAULT NULL;
 DECLARE CONTINUE HANDLER FOR NOT FOUND SET v_muestreo=NULL;
 SELECT id INTO v_id FROM salidas_campo WHERE id=OLD.salida_id FOR UPDATE;
 SELECT id INTO v_muestreo FROM muestreos WHERE salida_id=OLD.salida_id OR salida_id=NEW.salida_id LIMIT 1 FOR UPDATE;
 IF v_muestreo IS NOT NULL THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Salida con muestreos: asignaciones inmutables';
 END IF;
END$$
DELIMITER ;
