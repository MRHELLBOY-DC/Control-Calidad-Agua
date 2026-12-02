[CmdletBinding()]
param()
$ErrorActionPreference='Stop'
$repo=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
Push-Location $repo
$helper='aquacontrol-smoke-source'
$created=$false
try {
  # Copia únicamente scripts a volumen temporal del contenedor; no despliega ni hace push.
  & docker create --name $helper --entrypoint sleep --mount 'type=bind,source=/var/run/docker.sock,target=/var/run/docker.sock' --mount 'type=volume,source=aquacontrol-deploy-private,target=/private,readonly' --mount 'type=volume,source=aquacontrol-deploy,target=/deploy' aquacontrol-runner:2.338.2 300 | Out-Null
  if($LASTEXITCODE -ne 0){throw 'Crear helper falló.'}
  $created=$true
  & docker cp infrastructure/scripts "${helper}:/tmp/scripts"
  if($LASTEXITCODE -ne 0){throw 'Copiar scripts falló.'}
  & docker start $helper | Out-Null
  & docker exec $helper /usr/local/bin/aquacontrol-runner exec bash /tmp/scripts/smoke-test.sh
  if($LASTEXITCODE -ne 0){throw 'Smoke falló.'}
} finally {if($created){& docker rm -f $helper | Out-Null}; Pop-Location}
