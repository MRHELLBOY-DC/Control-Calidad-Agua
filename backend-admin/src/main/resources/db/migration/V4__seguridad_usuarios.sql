ALTER TABLE usuarios
 ADD COLUMN token_version BIGINT NOT NULL DEFAULT 0,
 DROP CHECK ck_usuario_hash,
 ADD CONSTRAINT ck_usuario_token_version CHECK(token_version >= 0),
 ADD CONSTRAINT ck_usuario_hash CHECK(
  password_hash LIKE 'pbkdf2-sha256$600000$%'
  OR (LEFT(password_hash,4) IN ('$2a$','$2b$','$2y$')
      AND LENGTH(password_hash)=60
      AND SUBSTRING(password_hash,5,2) IN ('10','11','12','13','14','15','16')
      AND SUBSTRING(password_hash,7,1)='$')
 );
