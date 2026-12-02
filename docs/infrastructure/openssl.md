# OpenSSL en contenedor temporal

No se instala OpenSSL en Windows. infrastructure/openssl/Dockerfile usa Alpine 3.24.4 y apk instala OpenSSL. La imagen auxiliar agua-openssl:3.24.4 se construye desde código versionado y se usa con docker run --rm. La generación se ejecuta con network none. No hay noveno servicio permanente.

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File infrastructure/scripts/generar-certificados.ps1
```

El script monta infrastructure/certs en /certs y generar.sh read-only. Los archivos quedan en el host. Configuración versionada: certs/config/ca.cnf y server.cnf. Resultados ignorados: ca/ca.key, ca.crt, ca.srl y contraseña DPAPI; server/aquacontrol.key, csr y crt; backups.

Operaciones equivalentes dentro del contenedor, ejecutadas por generar.sh:

```sh
openssl genpkey -algorithm RSA -aes-256-cbc -pass file:ca/.ca-password -pkeyopt rsa_keygen_bits:4096 -out ca/ca.key
openssl req -new -x509 -sha256 -days 3650 -key ca/ca.key -passin file:ca/.ca-password -out ca/ca.crt -config config/ca.cnf
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out server/aquacontrol.key
openssl req -new -sha256 -key server/aquacontrol.key -out server/aquacontrol.csr -config config/server.cnf
openssl x509 -req -sha256 -days 365 -in server/aquacontrol.csr -CA ca/ca.crt -CAkey ca/ca.key -passin file:ca/.ca-password -CAcreateserial -CAserial ca/ca.srl -out server/aquacontrol.crt -extfile config/server.cnf -extensions v3_server
openssl verify -CAfile ca/ca.crt -purpose sslserver -verify_hostname admin.aquacontrol.test server/aquacontrol.crt
```

La implementación real genera primero en staging, valida propósito/nombres/CSR/correspondencia de claves, respalda y solo después actualiza los archivos servidos. No ejecutar los comandos ilustrativos directamente sobre archivos existentes para saltarse esas garantías. [Referencia OpenSSL x509](https://docs.openssl.org/3.5/man1/openssl-x509/).

Consultar certificado sin claves privadas, desde PowerShell:

```powershell
$certs=(Resolve-Path infrastructure/certs).Path
docker run --rm --network none --mount "type=bind,source=$certs,target=/certs,readonly" agua-openssl:3.24.4 x509 -in /certs/server/aquacontrol.crt -noout -issuer -subject -dates -fingerprint -sha256 -ext subjectAltName,extendedKeyUsage,basicConstraints,keyUsage
docker run --rm --network none --mount "type=bind,source=$certs,target=/certs,readonly" agua-openssl:3.24.4 verify -CAfile /certs/ca/ca.crt -purpose sslserver -verify_hostname aquacontrol.test /certs/server/aquacontrol.crt
```

Las claves públicas extraídas de certificado y clave privada se comparan con cmp; nunca se imprime la clave privada. La CA válida se reutiliza. Una CA incompleta, vencida o sin suficiente vigencia para otro certificado anual provoca error y exige revisión manual; no se reemplaza silenciosamente.

Se revisó el ejemplo del docente en ../CleanArquitecture26-II-main/deploy/nginx.conf y nginx.Dockerfile. El contenido encontrado solo configura HTTP80, sin CA/OpenSSL/SAN versionados. No se modificó ni se copiaron claves de ese proyecto. AquaControl aplica el procedimiento solicitado de CA propia y OpenSSL en Docker.
