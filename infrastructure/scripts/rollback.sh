#!/usr/bin/env bash
set -Eeuo pipefail
here=$(cd "$(dirname "$0")" && pwd)
source "$here/cicd-common.sh"
if [[ ${1:-} != --automatic || $(readlink /proc/self/fd/9 2>/dev/null || true) != "$state/deploy.lock" ]]; then
  exec 9>"$state/deploy.lock"
fi
flock -n 9 || fail 'Otro despliegue tiene el lock.'
[[ -s $state/previous.json && -s $state/current.json ]] || fail 'No existe versión anterior.'
old_schema=$(jq -r .schema "$state/previous.json")
comparison="$state/current.json"
[[ ! -s $state/pending.json ]] || comparison="$state/pending.json"
[[ $old_schema == $(jq -r .schema "$comparison") ]] || fail 'Rollback bloqueado por cambios de esquema; evaluar compatibilidad y backup.'
verify_volumes
release=$(jq -r .release "$state/previous.json")
config=$(jq -r .config "$state/previous.json")
export REDEPLOY_ALL=1
active_config="$release/$config"
[[ $release == "$DEPLOY_ROOT/releases/"* && -s $release/$config ]] || fail 'Estado de rollback inválido.'
compose() { docker compose --project-name "$COMPOSE_PROJECT_NAME" -f "$release/$config" "$@"; }
for s in backend-admin file-service frontend-admin frontend-public-1 frontend-public-2; do
  docker image inspect "$(jq -r --arg s "$s" '.services[$s].image' "$release/$config")" >/dev/null
done
update_app
bash "$here/smoke-test.sh"
cp "$state/current.json" "$state/failed-or-replaced.json"
jq --arg date "$(date -u +%FT%TZ)" '.status="rolled-back" | .rollbackDate=$date' "$state/previous.json" > "$state/current.json"
rm -f "$state/pending.json"
echo 'Rollback de imágenes completado. No se restauró ni eliminó la base de datos.'
