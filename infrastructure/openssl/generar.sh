#!/bin/sh
set -eu
umask 077
cd /certs
mkdir -p ca server backups
if [ -e ca/ca.key ] || [ -e ca/ca.crt ] || [ -e ca/.ca-password ]; then
  test -f ca/ca.key && test -f ca/ca.crt && test -f ca/.ca-password || { echo 'CA incompleta: revisar los archivos; no se regenera automaticamente.' >&2; exit 1; }
else
  openssl rand -base64 48 > ca/.ca-password
  openssl genpkey -algorithm RSA -aes-256-cbc -pass file:ca/.ca-password -pkeyopt rsa_keygen_bits:4096 -out ca/ca.key 2>/dev/null
  openssl req -new -x509 -sha256 -days 3650 -key ca/ca.key -passin file:ca/.ca-password -out ca/ca.crt -config config/ca.cnf
fi
openssl x509 -checkend 31536000 -noout -in ca/ca.crt || { echo 'La CA no cubre otro ano de validez; rotacion manual necesaria.' >&2; exit 1; }
openssl verify -check_ss_sig -CAfile ca/ca.crt ca/ca.crt
stage=$(mktemp -d /certs/.staging-XXXXXXXX)
trap 'rm -rf "$stage"' EXIT
openssl pkey -in ca/ca.key -passin file:ca/.ca-password -pubout > "$stage/ca-key.pub"
openssl x509 -in ca/ca.crt -pubkey -noout > "$stage/ca-cert.pub"
cmp "$stage/ca-key.pub" "$stage/ca-cert.pub"
validate() {
  openssl req -in "$1/aquacontrol.csr" -verify -noout
  openssl verify -CAfile ca/ca.crt -purpose sslserver -verify_hostname aquacontrol.test "$1/aquacontrol.crt"
  openssl verify -CAfile ca/ca.crt -purpose sslserver -verify_hostname admin.aquacontrol.test "$1/aquacontrol.crt"
  openssl pkey -in "$1/aquacontrol.key" -pubout > "$stage/server-key.pub"
  openssl x509 -in "$1/aquacontrol.crt" -pubkey -noout > "$stage/server-cert.pub"
  cmp "$stage/server-key.pub" "$stage/server-cert.pub"
}
reuse=false
if [ "${RENEW:-false}" = false ] && [ -f server/aquacontrol.key ] && [ -f server/aquacontrol.crt ] && [ -f server/aquacontrol.csr ]; then
  if openssl x509 -checkend "${RENEW_BEFORE_SECONDS:-2592000}" -noout -in server/aquacontrol.crt; then
    validate server
    reuse=true
  fi
fi
if [ "$reuse" = false ]; then
  openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out "$stage/aquacontrol.key" 2>/dev/null
  openssl req -new -sha256 -key "$stage/aquacontrol.key" -out "$stage/aquacontrol.csr" -config config/server.cnf
  openssl x509 -req -sha256 -days 365 -in "$stage/aquacontrol.csr" -CA ca/ca.crt -CAkey ca/ca.key -passin file:ca/.ca-password -CAcreateserial -CAserial ca/ca.srl -out "$stage/aquacontrol.crt" -extfile config/server.cnf -extensions v3_server
  validate "$stage"
  backup="backups/$(date -u +%Y%m%dT%H%M%SZ)-$(openssl rand -hex 4)"
  mkdir -p "$backup"
  for name in aquacontrol.key aquacontrol.csr aquacontrol.crt; do
    if [ -f "server/$name" ]; then cp -p "server/$name" "$backup/$name"; fi
  done
  # Conservar inodos: los bind mounts de archivos deben ver el contenido renovado.
  # Los workers existentes usan el certificado ya cargado hasta nginx -s reload.
  if ! (for name in aquacontrol.key aquacontrol.csr aquacontrol.crt; do cat "$stage/$name" > "server/$name"; done) || ! validate server; then
    for name in aquacontrol.key aquacontrol.csr aquacontrol.crt; do
      if [ -f "$backup/$name" ]; then cat "$backup/$name" > "server/$name"; fi
    done
    echo 'No se pudo instalar el certificado; se restauro la copia anterior.' >&2; exit 1
  fi
fi
chmod 600 ca/ca.key ca/.ca-password
chmod 640 server/aquacontrol.key
# El unico consumidor de la clave del servidor es el usuario nginx (UID/GID101).
chown 101:101 server/aquacontrol.key
chmod 644 ca/ca.crt server/aquacontrol.crt server/aquacontrol.csr
openssl x509 -in ca/ca.crt -noout -subject -issuer -dates -fingerprint -sha256
openssl x509 -in server/aquacontrol.crt -noout -subject -issuer -dates -serial -fingerprint -sha256 -ext subjectAltName,extendedKeyUsage,basicConstraints,keyUsage
