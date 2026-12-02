#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
export DEPLOY_ROOT=${DEPLOY_ROOT:-/deploy} DEPLOY_PRIVATE=${DEPLOY_PRIVATE:-/private}
export COMPOSE_PROJECT_NAME=${COMPOSE_PROJECT_NAME:-agua-stage2-verificacion}
[[ $COMPOSE_PROJECT_NAME == agua-stage2-verificacion ]] || { echo 'Proyecto Compose inesperado.' >&2; exit 1; }
state="$DEPLOY_ROOT/state"
mkdir -p "$state"
fail() { echo "ERROR: $*" >&2; return 1; }
container_id() { docker ps -aq --filter "label=com.docker.compose.project=$COMPOSE_PROJECT_NAME" --filter "label=com.docker.compose.service=$1"; }
wait_healthy() {
  local service=$1 id status
  id=$(container_id "$service"); [[ -n $id && $id != *$'\n'* ]] || fail "Contenedor ambiguo o ausente: $service"
  for ((i=0;i<120;i++)); do
    status=$(docker inspect -f '{{.State.Status}}/{{if .State.Health}}{{.State.Health.Status}}{{end}}' "$id")
    [[ $status != running/healthy ]] || return 0
    [[ $status != exited/* && $status != dead/* ]] || fail "Servicio detenido: $service"
    sleep 2
  done
  fail "Healthcheck agotado: $service"
}
compose() { docker compose --project-name "$COMPOSE_PROJECT_NAME" -f "$release/compose.runtime.json" "$@"; }
verify_volumes() {
  local actual
  actual=$(docker inspect "$(container_id mysql)" -f '{{range .Mounts}}{{if eq .Destination "/var/lib/mysql"}}{{.Name}}{{end}}{{end}}')
  [[ $actual == agua-stage2-verificacion_mysql_data ]] || fail 'Volumen MySQL inesperado.'
  actual=$(docker inspect "$(container_id file-service)" -f '{{range .Mounts}}{{if eq .Destination "/app/uploads"}}{{.Name}}{{end}}{{end}}')
  [[ $actual == agua-stage2-verificacion_water-files ]] || fail 'Volumen multimedia inesperado.'
}
maintenance_on() {
  # Ventana explícita: evita HTML de una versión con JS/CSS de otra durante rolling.
  docker stop "$(container_id load-balancer)" >/dev/null
  touch "$state/maintenance"
}
maintenance_off() {
  docker start "$(container_id load-balancer)" >/dev/null
  wait_healthy load-balancer
  rm -f "$state/maintenance"
}
should_update() {
  local service=$1 desired current old_config old_release old_name before after
  [[ ${REDEPLOY_ALL:-0} != 1 ]] || return 0
  desired=$(jq -er --arg s "$service" '.services[$s].image' "${active_config:-$release/compose.runtime.json}")
  desired=$(docker image inspect "$desired" -f '{{.Id}}')
  current=$(docker inspect "$(container_id "$service")" -f '{{.Image}}')
  [[ $desired == "$current" ]] || return 0
  [[ -s $state/current.json ]] || return 0
  old_release=$(jq -er .release "$state/current.json")
  old_name=$(jq -er .config "$state/current.json")
  old_config="$old_release/$old_name"
  [[ -s $old_config ]] || return 0
  before=$(jq -cS --arg s "$service" '.services[$s] | del(.build,.image,.depends_on,.pull_policy)' "$old_config")
  after=$(jq -cS --arg s "$service" '.services[$s] | del(.build,.image,.depends_on,.pull_policy)' "${active_config:-$release/compose.runtime.json}")
  [[ $before != "$after" ]]
}
update_app() {
  local s
  for s in file-service backend-admin frontend-admin; do
    if ! should_update "$s"; then echo "Sin cambios de imagen/configuración: $s"; continue; fi
    echo "Actualizando $s"
    compose up -d --no-deps --no-build --pull never --wait --wait-timeout 240 "$s"
    wait_healthy "$s"
  done
  if should_update frontend-public-1 || should_update frontend-public-2; then
    maintenance_on
    for s in frontend-public-1 frontend-public-2; do
      echo "Actualizando $s (ventana pública controlada)"
      compose up -d --no-deps --no-build --pull never --wait --wait-timeout 120 "$s"
      wait_healthy "$s"
    done
  fi
  compose up -d --no-deps --no-build --pull never --wait --wait-timeout 120 load-balancer reverse-proxy
  maintenance_off
  docker exec "$(container_id reverse-proxy)" nginx -t
  docker exec "$(container_id load-balancer)" nginx -t
}
