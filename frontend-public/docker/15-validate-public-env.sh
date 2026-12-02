#!/bin/sh
set -eu
case "$PUBLIC_DIAGNOSTICS" in true|false) ;; *) echo 'PUBLIC_DIAGNOSTICS debe ser true o false.' >&2; exit 1;; esac
if ! printf '%s' "$PUBLIC_INSTANCE_ID" | grep -Eq '^[A-Za-z0-9._-]{1,64}$'; then
  echo 'PUBLIC_INSTANCE_ID debe contener 1 a 64 caracteres alfanumericos, punto, guion o guion bajo.' >&2; exit 1
fi
if ! printf '%s' "$PUBLIC_API_UPSTREAM" | grep -Eq '^https?://[A-Za-z0-9._-]+(:[0-9]{1,5})?$'; then
  echo 'PUBLIC_API_UPSTREAM debe ser un origen HTTP(S) sin rutas, credenciales ni parametros.' >&2; exit 1
fi
