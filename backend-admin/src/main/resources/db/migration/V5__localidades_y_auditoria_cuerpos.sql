-- Preflight: detecta colisiones al compactar espacios antes de modificar tablas permanentes.
-- Si existen duplicados historicos, la migracion falla y requiere una resolucion explicita.
CREATE TEMPORARY TABLE validacion_nombres_catalogos (
 ambito VARCHAR(20) NOT NULL,
 padre BIGINT NOT NULL,
 nombre VARCHAR(150) NOT NULL,
 UNIQUE(ambito,padre,nombre),
 CHECK(CHAR_LENGTH(nombre)>0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
INSERT INTO validacion_nombres_catalogos SELECT 'DEPARTAMENTO',0,TRIM(REGEXP_REPLACE(nombre,'[[:space:]]+',' ')) FROM departamentos;
INSERT INTO validacion_nombres_catalogos SELECT 'MUNICIPIO',departamento_id,TRIM(REGEXP_REPLACE(nombre,'[[:space:]]+',' ')) FROM municipios;
INSERT INTO validacion_nombres_catalogos SELECT 'COMUNIDAD',municipio_id,TRIM(REGEXP_REPLACE(nombre,'[[:space:]]+',' ')) FROM comunidades;
INSERT INTO validacion_nombres_catalogos SELECT 'CUERPO',id,TRIM(REGEXP_REPLACE(nombre,'[[:space:]]+',' ')) FROM cuerpos_agua;
UPDATE departamentos SET nombre=TRIM(REGEXP_REPLACE(nombre,'[[:space:]]+',' '));
UPDATE municipios SET nombre=TRIM(REGEXP_REPLACE(nombre,'[[:space:]]+',' '));
UPDATE comunidades SET nombre=TRIM(REGEXP_REPLACE(nombre,'[[:space:]]+',' '));
UPDATE cuerpos_agua SET nombre=TRIM(REGEXP_REPLACE(nombre,'[[:space:]]+',' '));
DROP TEMPORARY TABLE validacion_nombres_catalogos;

ALTER TABLE cuerpos_agua
 ADD COLUMN creado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
 ADD COLUMN actualizado_en DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
 ADD CONSTRAINT ck_cuerpo_fechas CHECK(actualizado_en >= creado_en),
 ADD INDEX idx_cuerpo_tipo_nombre(tipo,nombre);

DELIMITER $$
CREATE TRIGGER normalizar_departamentos_insert BEFORE INSERT ON departamentos FOR EACH ROW
BEGIN
 SET NEW.nombre=TRIM(REGEXP_REPLACE(NEW.nombre,'[[:space:]]+',' '));
 IF CHAR_LENGTH(NEW.nombre)=0 THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre geografico obligatorio';
 END IF;
END$$
CREATE TRIGGER normalizar_departamentos_update BEFORE UPDATE ON departamentos FOR EACH ROW
BEGIN
 SET NEW.nombre=TRIM(REGEXP_REPLACE(NEW.nombre,'[[:space:]]+',' '));
 IF CHAR_LENGTH(NEW.nombre)=0 THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre geografico obligatorio';
 END IF;
END$$
CREATE TRIGGER normalizar_municipios_insert BEFORE INSERT ON municipios FOR EACH ROW
BEGIN
 SET NEW.nombre=TRIM(REGEXP_REPLACE(NEW.nombre,'[[:space:]]+',' '));
 IF CHAR_LENGTH(NEW.nombre)=0 THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre geografico obligatorio';
 END IF;
END$$
CREATE TRIGGER normalizar_municipios_update BEFORE UPDATE ON municipios FOR EACH ROW
BEGIN
 SET NEW.nombre=TRIM(REGEXP_REPLACE(NEW.nombre,'[[:space:]]+',' '));
 IF CHAR_LENGTH(NEW.nombre)=0 THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre geografico obligatorio';
 END IF;
END$$
CREATE TRIGGER normalizar_comunidades_insert BEFORE INSERT ON comunidades FOR EACH ROW
BEGIN
 SET NEW.nombre=TRIM(REGEXP_REPLACE(NEW.nombre,'[[:space:]]+',' '));
 IF CHAR_LENGTH(NEW.nombre)=0 THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre geografico obligatorio';
 END IF;
END$$
CREATE TRIGGER normalizar_comunidades_update BEFORE UPDATE ON comunidades FOR EACH ROW
BEGIN
 SET NEW.nombre=TRIM(REGEXP_REPLACE(NEW.nombre,'[[:space:]]+',' '));
 IF CHAR_LENGTH(NEW.nombre)=0 THEN
  SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre geografico obligatorio';
 END IF;
END$$
CREATE TRIGGER normalizar_cuerpos_agua_insert BEFORE INSERT ON cuerpos_agua FOR EACH ROW
BEGIN
 SET NEW.nombre=TRIM(REGEXP_REPLACE(NEW.nombre,'[[:space:]]+',' '));
 IF CHAR_LENGTH(NEW.nombre)=0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre de cuerpo de agua obligatorio'; END IF;
END$$
CREATE TRIGGER normalizar_cuerpos_agua_update BEFORE UPDATE ON cuerpos_agua FOR EACH ROW
BEGIN
 SET NEW.nombre=TRIM(REGEXP_REPLACE(NEW.nombre,'[[:space:]]+',' '));
 IF CHAR_LENGTH(NEW.nombre)=0 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Nombre de cuerpo de agua obligatorio'; END IF;
END$$
DELIMITER ;
