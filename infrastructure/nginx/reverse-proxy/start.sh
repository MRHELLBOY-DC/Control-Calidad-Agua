#!/bin/sh
set -eu
limit=${PROXY_MAX_REQUEST_SIZE:-101MB}
if ! printf '%s' "$limit" | grep -Eq '^[1-9][0-9]*([kKmMgG]|[kKmMgG][bB])?$'; then
  echo 'PROXY_MAX_REQUEST_SIZE debe ser un tamano valido.' >&2; exit 1
fi
limit=$(printf '%s' "$limit" | sed -E 's/([kKmMgG])[bB]$/\1/')
printf 'client_max_body_size %s;\n' "$limit" > /tmp/limits.conf
port=${PROXY_HTTPS_PORT:-443}
case "$port" in ''|*[!0-9]*) echo 'Puerto HTTPS invalido.' >&2; exit 1;; esac
[ "$port" -ge 1 ] && [ "$port" -le 65535 ] || exit 1
suffix=":$port"
[ "$port" != 443 ] || suffix=''
printf 'map $host $external_https_port { default %s; }\n' "$port" > /tmp/https-port.conf
: > /tmp/redirects.conf
for domain in aquacontrol.test admin.aquacontrol.test; do
  printf 'server { listen 80; server_name %s; return 308 https://%s%s$request_uri; }\n' "$domain" "$domain" "$suffix" >> /tmp/redirects.conf
done
exec nginx -g 'daemon off;'
