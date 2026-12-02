#!/usr/bin/env bash
set -Eeuo pipefail
umask 077
# Root solamente ajusta propiedad y grupo del socket; los jobs son UID 1001.
if [[ $(id -u) == 0 ]]; then
  [[ -S /var/run/docker.sock ]] || { echo 'Falta el socket Docker.' >&2; exit 1; }
  socket_gid=$(stat -c %g /var/run/docker.sock)
  group_name=$(getent group "$socket_gid" | cut -d: -f1 || true)
  if [[ -z $group_name ]]; then group_name=docker-host; groupadd -g "$socket_gid" "$group_name"; fi
  usermod -aG "$group_name" runner
  mkdir -p /deploy/state /deploy/releases
  chown runner:runner /runner-data /deploy /deploy/state /deploy/releases
  chmod 700 /runner-data /deploy /deploy/state /deploy/releases
  exec gosu runner "$0" "$@"
fi
if [[ ${1:-} == diagnostics ]]; then
  docker version && docker info --format '{{.OSType}}' && docker compose version && docker ps --format '{{.Names}}'
  exit
fi
if [[ ${1:-} == exec ]]; then shift; exec "$@"; fi
if [[ ${1:-} == rollback || ${1:-} == smoke ]]; then
  release=$(jq -er .release /deploy/state/current.json)
  [[ $release == /deploy/releases/* && -d $release ]] || { echo 'No existe release desplegado válido.' >&2; exit 1; }
  script=rollback.sh
  [[ $1 != smoke ]] || script=smoke-test.sh
  exec bash "$release/infrastructure/scripts/$script"
fi
: "${GITHUB_REPOSITORY_URL:?Falta GITHUB_REPOSITORY_URL}"
[[ $GITHUB_REPOSITORY_URL == https://github.com/MRHELLBOY-DC/Control-Calidad-Agua || $GITHUB_REPOSITORY_URL == https://github.com/MRHELLBOY-DC/Control-Calidad-Agua.git ]] || { echo 'Repositorio no autorizado.' >&2; exit 1; }
[[ ${RUNNER_WORKDIR:-_work} =~ ^[a-zA-Z0-9_-]+$ ]] || { echo 'RUNNER_WORKDIR debe ser un nombre simple.' >&2; exit 1; }
# El listener resuelve su ubicación real desde bin/. Los symlinks desplazarían
# .runner/.credentials a /opt y se perderían al recrear el contenedor.
# Copiar distribución completa, sin --delete: conservar registro, logs y _work.
rsync -a --copy-links /opt/runner/ /runner-data/
cd /runner-data
if [[ -f .runner ]]; then
  actual=$(jq -r .gitHubUrl .runner)
  actual=${actual%/}
  expected=${GITHUB_REPOSITORY_URL%/}
  [[ ${actual%.git} == ${expected%.git} ]] || { echo 'Registro persistente pertenece a otro repositorio.' >&2; exit 1; }
else
  : "${RUNNER_TOKEN:?Obtener token temporal en Settings > Actions > Runners}"
  ./config.sh --unattended --url "$GITHUB_REPOSITORY_URL" --token "$RUNNER_TOKEN" --name "${RUNNER_NAME:-aquacontrol-runner}" --labels "${RUNNER_LABELS:-aquacontrol,docker,deploy}" --work "${RUNNER_WORKDIR:-_work}" --disableupdate
fi
unset RUNNER_TOKEN
export RUNNER_MANUALLY_TRAP_SIG=1
child=''
stop() {
  [[ -n $child ]] || return 0
  # SIGINT puede heredarse ignorada por procesos Bash en segundo plano.
  # El listener recibe TERM directamente para cerrar su sesión antes de salir.
  pkill -TERM -s "$child" -f '[/]Runner.Listener run' 2>/dev/null || kill -TERM "$child" 2>/dev/null || true
}
trap stop TERM INT
setsid ./run.sh & child=$!
wait "$child" || { status=$?; wait "$child" 2>/dev/null || true; exit "$status"; }
