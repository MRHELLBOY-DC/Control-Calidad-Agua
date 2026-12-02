[CmdletBinding()]
param()
$ErrorActionPreference='Stop'
$repo=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
Push-Location $repo
try {
  & docker compose -f infrastructure/runner/docker-compose.runner.yml config --quiet
  if($LASTEXITCODE -ne 0){throw 'Compose runner inválido.'}
  # Solo diagnóstico: no intenta config.sh ni escribe en GitHub.
  & docker compose -f infrastructure/runner/docker-compose.runner.yml run --rm --no-deps github-runner diagnostics
  if($LASTEXITCODE -ne 0){throw 'Diagnóstico del runner falló.'}
} finally {Pop-Location}
