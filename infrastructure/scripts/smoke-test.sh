#!/usr/bin/env bash
set -Eeuo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/cicd-common.sh"
verify_volumes
for s in mysql file-service backend-admin frontend-admin frontend-public-1 frontend-public-2 load-balancer reverse-proxy; do wait_healthy "$s"; done
rp=$(container_id reverse-proxy)
network="${COMPOSE_PROJECT_NAME}_frontend-network"
helper="aquacontrol-smoke-$RANDOM-$$"
cleanup() { docker rm -f "$helper" >/dev/null 2>&1 || true; }
trap cleanup EXIT
docker create --name "$helper" --network "$network" --user 1001:1001 --entrypoint sleep aquacontrol-runner:2.338.2 300 >/dev/null
docker cp "$DEPLOY_PRIVATE/ca.crt" "$helper:/tmp/ca.crt"
docker start "$helper" >/dev/null
request() {
  docker exec "$helper" curl --noproxy '*' --silent --show-error --max-time 15 --cacert /tmp/ca.crt --connect-to "aquacontrol.test:443:$rp:443" --connect-to "admin.aquacontrol.test:443:$rp:443" "$@"
}
check() { local expected=$1 url=$2 code; code=$(request -o /dev/null -w '%{http_code}' "$url"); [[ $code == "$expected" ]] || fail "Smoke HTTP $code (esperado $expected): $url"; }
check 200 https://aquacontrol.test/
check 200 https://admin.aquacontrol.test/
check 200 https://aquacontrol.test/api/public/estadisticas
check 403 https://aquacontrol.test/api/usuarios
code=$(request -o /dev/null -w '%{http_code}' https://admin.aquacontrol.test/api/usuarios)
[[ $code == 401 || $code == 403 ]] || fail 'API privada accesible sin JWT.'
code=$(request -X POST -o /dev/null -w '%{http_code}' https://aquacontrol.test/api/public/estadisticas)
[[ $code == 405 || $code == 403 ]] || fail 'API pública acepta escritura.'
redirect=$(docker exec "$helper" curl --noproxy '*' -sSI -H 'Host: aquacontrol.test' "http://$rp/ruta?prueba=1")
[[ $redirect == *'308'* && $redirect == *'https://aquacontrol.test/ruta?prueba=1'* ]] || fail 'Redirección HTTPS incorrecta.'
instances=''
for ((n=0;n<20;n++)); do
  h=$(request --fail -D - -o /dev/null https://aquacontrol.test/)
  instances+="$h"$'\n'
done
for instance in frontend-public-1 frontend-public-2; do grep -qi "X-AquaControl-Instance: $instance" <<<"$instances" || fail "Sin tráfico demostrado a $instance"; done
a=$(docker inspect "$(container_id frontend-public-1)" -f '{{.Image}}')
b=$(docker inspect "$(container_id frontend-public-2)" -f '{{.Image}}')
[[ $a == "$b" ]] || fail 'Instancias públicas con imágenes distintas.'
# Readiness incluye MySQL. Probar además la credencial interna sin imprimirla.
docker exec "$(container_id backend-admin)" sh -c 'curl -fsS http://127.0.0.1:8080/actuator/health/readiness >/dev/null; curl -sS -o /dev/null -w "%{http_code}" -H "X-Service-Key: $FILE_SERVICE_KEY" "$FILE_SERVICE_URL/api/files/00000000-0000-0000-0000-000000000000/metadata"' | grep -qx 404 || fail 'Comunicación autenticada backend/file-service falló.'
echo 'Smoke OK: 8 healthchecks, HTTPS/CA, protección privada, 20 respuestas/balanceo, misma imagen, MySQL y file-service.'
