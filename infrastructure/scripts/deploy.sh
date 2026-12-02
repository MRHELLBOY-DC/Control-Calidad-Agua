#!/usr/bin/env bash
set -Eeuo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/cicd-common.sh"
exec 9>"$state/deploy.lock"
flock -n 9 || fail 'Ya existe un despliegue/rollback en curso.'
: "${DEPLOY_SHA:?Falta SHA autorizado}"
: "${CI_RUN_ID:?Falta ejecución CI aprobada}"
: "${GH_TOKEN:?Falta token efímero de Actions con actions:read}"
[[ $DEPLOY_SHA =~ ^[a-f0-9]{40}$ && $CI_RUN_ID =~ ^[0-9]+$ ]] || fail 'SHA/CI inválidos.'
[[ $(git rev-parse HEAD) == "$DEPLOY_SHA" ]] || fail 'Checkout no corresponde al SHA probado.'
git diff --quiet HEAD -- || fail 'Checkout modificado.'
repo=MRHELLBOY-DC/Control-Calidad-Agua
run=$(curl --fail --silent --show-error --header "Authorization: Bearer $GH_TOKEN" --header 'Accept: application/vnd.github+json' "https://api.github.com/repos/$repo/actions/runs/$CI_RUN_ID")
python3 "$here/verify-ci-run.py" "$DEPLOY_SHA" <<<"$run"
unset run GH_TOKEN
docker info >/dev/null
docker compose version >/dev/null
verify_volumes
for p in app.env ca.crt server/aquacontrol.crt server/aquacontrol.key google-maps-key; do [[ -s "$DEPLOY_PRIVATE/$p" ]] || fail "Falta configuración privada: $p"; done
for domain in aquacontrol.test admin.aquacontrol.test; do
  openssl verify -CAfile "$DEPLOY_PRIVATE/ca.crt" -purpose sslserver -verify_hostname "$domain" "$DEPLOY_PRIVATE/server/aquacontrol.crt"
done
openssl x509 -in "$DEPLOY_PRIVATE/server/aquacontrol.crt" -checkend 86400 -noout
cert_public=$(openssl x509 -in "$DEPLOY_PRIVATE/server/aquacontrol.crt" -pubkey -noout | openssl pkey -pubin -outform DER | sha256sum)
key_public=$(openssl pkey -in "$DEPLOY_PRIVATE/server/aquacontrol.key" -pubout -outform DER | sha256sum)
[[ $cert_public == "$key_public" ]] || fail 'Certificado y clave del servidor no corresponden.'
release="$DEPLOY_ROOT/releases/$DEPLOY_SHA"
[[ ! -e $release ]] || fail 'Release ya existe: investigar estado anterior; no sobrescribirlo.'
mkdir -p "$release"
# Código versionado: legible también para usuarios sin root de las imágenes.
# El umask077 exterior sigue protegiendo estado y Compose con secretos resueltos.
git archive "$DEPLOY_SHA" | (umask 022; tar --no-same-permissions --no-same-owner -x -C "$release")
python3 "$here/prepare-nginx-config.py" "$release/infrastructure/nginx"
export DEPLOY_MOUNT=$(docker volume inspect "${DEPLOY_VOLUME:-aquacontrol-deploy}" -f '{{.Mountpoint}}')
export PRIVATE_MOUNT=$(docker volume inspect "${PRIVATE_VOLUME:-aquacontrol-deploy-private}" -f '{{.Mountpoint}}')
export BACKEND_ADMIN_IMAGE="aquacontrol-backend:$DEPLOY_SHA" FILE_SERVICE_IMAGE="aquacontrol-file-service:$DEPLOY_SHA" FRONTEND_ADMIN_IMAGE="aquacontrol-admin:$DEPLOY_SHA" FRONTEND_PUBLIC_IMAGE="aquacontrol-public:$DEPLOY_SHA"
docker compose --env-file "$DEPLOY_PRIVATE/app.env" -f "$release/docker-compose.yml" config --format json | python3 "$here/render-deployment.py" > "$release/compose.runtime.json"
chmod 600 "$release/compose.runtime.json"
compose config --quiet
jq -e '.volumes.mysql_data.name=="agua-stage2-verificacion_mysql_data" and .volumes["water-files"].name=="agua-stage2-verificacion_water-files"' "$release/compose.runtime.json" >/dev/null || fail 'El modelo apunta a otros volúmenes.'
previous="$state/current.json"
new_schema=$(python3 "$here/migration-fingerprint.py" "$release/backend-admin/src/main/resources/db/migration")
if [[ -f $previous ]]; then
  old_schema=$(jq -r .schema "$previous")
else
  docker cp "$(container_id backend-admin):/app/app.jar" "$state/bootstrap-backend.jar"
  old_schema=$(python3 "$here/migration-fingerprint.py" "$state/bootstrap-backend.jar")
fi
if [[ $old_schema != "$new_schema" ]]; then
  [[ -s "$DEPLOY_PRIVATE/schema-approval-$DEPLOY_SHA" ]] || fail 'Migraciones cambiaron: requiere backup y aprobación privada por SHA.'
fi
# Construir todo ANTES de tocar los contenedores existentes.
compose build backend-admin file-service frontend-admin frontend-public-1
for image in "$BACKEND_ADMIN_IMAGE" "$FILE_SERVICE_IMAGE" "$FRONTEND_ADMIN_IMAGE" "$FRONTEND_PUBLIC_IMAGE"; do docker image inspect "$image" >/dev/null; done
if [[ ! -f $previous ]]; then
  export REDEPLOY_ALL=1
  cp "$release/compose.runtime.json" "$release/compose.baseline.json"
  for s in backend-admin file-service frontend-admin frontend-public-1 frontend-public-2; do
    img=$(docker inspect "$(container_id "$s")" -f '{{.Image}}')
    jq --arg s "$s" --arg img "$img" '.services[$s].image=$img' "$release/compose.baseline.json" > "$release/baseline.tmp"
    mv "$release/baseline.tmp" "$release/compose.baseline.json"
  done
  jq -n --arg release "$release" --arg schema "$old_schema" '{sha:"baseline-local",release:$release,config:"compose.baseline.json",schema:$schema}' > "$state/current.json"
fi
cp "$state/current.json" "$state/previous.json"
jq -n --arg sha "$DEPLOY_SHA" --arg release "$release" --arg schema "$new_schema" --arg ci "$CI_RUN_ID" --arg date "$(date -u +%FT%TZ)" '{sha:$sha,release:$release,config:"compose.runtime.json",schema:$schema,ci:$ci,date:$date,status:"updating"}' > "$state/pending.json"
recover() {
  code=${1:-$?}
  trap - ERR INT TERM
  echo 'Despliegue falló; revisar state/pending.json.' >&2
  if [[ $(jq -r .schema "$state/previous.json") == "$new_schema" ]]; then
    if ! bash "$here/rollback.sh" --automatic; then echo 'Rollback falló: intervención manual requerida.' >&2; fi
  else
    echo 'Migración potencialmente incompatible: rollback automático bloqueado.' >&2
    if [[ -f $state/maintenance ]]; then maintenance_off || true; fi
  fi
  exit "$code"
}
trap recover ERR
trap 'recover 130' INT TERM
update_app
bash "$here/smoke-test.sh"
jq '.status="healthy"' "$state/pending.json" > "$state/current.json"
rm "$state/pending.json"
trap - ERR INT TERM
echo "Desplegado SHA $DEPLOY_SHA; CI $CI_RUN_ID; datos conservados."
