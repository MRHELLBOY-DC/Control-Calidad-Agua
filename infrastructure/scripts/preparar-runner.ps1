[CmdletBinding()]
param([switch]$ActualizarPrivados)
$ErrorActionPreference='Stop'
$repo=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
function Docker-Checked {
  & docker @args
  if($LASTEXITCODE -ne 0){throw 'Operación Docker fallida; no se muestran credenciales.'}
}
Push-Location $repo
$helper='aquacontrol-private-init'
$created=$false
$keyFile=Join-Path $repo 'tmp/cicd-google-key'
try {
  foreach($file in @('.env','infrastructure/certs/ca/ca.crt','infrastructure/certs/server/aquacontrol.crt','infrastructure/certs/server/aquacontrol.key')) {
    if(-not(Test-Path $file -PathType Leaf)){throw "Falta $file"}
  }
  Docker-Checked image inspect aquacontrol-runner:2.338.2 --format '{{.Id}}'
  Docker-Checked volume create aquacontrol-deploy-private
  Docker-Checked volume create aquacontrol-deploy
  Docker-Checked create --name $helper --network none --entrypoint bash --mount 'type=volume,source=aquacontrol-deploy-private,target=/private' aquacontrol-runner:2.338.2 -c 'sleep 300'
  $created=$true
  Docker-Checked start $helper
  & docker exec $helper test -f /private/app.env
  if($LASTEXITCODE -eq 0 -and -not $ActualizarPrivados){throw 'Configuración privada ya existe. No se sobrescribió. Usar -ActualizarPrivados solo tras revisar renovación/configuración.'}
  # Captura en memoria, nunca imprimir docker compose config --environment.
  $resolved=& docker compose config --environment
  if($LASTEXITCODE -ne 0){throw 'Compose no pudo resolver el entorno privado.'}
  $key=($resolved | Where-Object {$_ -like 'VITE_GOOGLE_MAPS_API_KEY=*'} | Select-Object -First 1)
  if(-not $key){throw 'Falta la clave de navegador Maps.'}
  $key=$key.Substring($key.IndexOf('=')+1)
  New-Item -ItemType Directory -Force tmp | Out-Null
  [IO.File]::WriteAllText($keyFile,$key,[Text.UTF8Encoding]::new($false))
  Docker-Checked exec $helper mkdir -p /private/server
  Docker-Checked cp .env "${helper}:/private/app.env"
  Docker-Checked cp infrastructure/certs/ca/ca.crt "${helper}:/private/ca.crt"
  Docker-Checked cp infrastructure/certs/server/aquacontrol.crt "${helper}:/private/server/aquacontrol.crt"
  Docker-Checked cp infrastructure/certs/server/aquacontrol.key "${helper}:/private/server/aquacontrol.key"
  Docker-Checked cp $keyFile "${helper}:/private/google-maps-key"
  Docker-Checked exec $helper bash -c 'chown -R 1001:1001 /private; chmod 700 /private /private/server; chmod 600 /private/app.env /private/google-maps-key; chmod 644 /private/ca.crt /private/server/aquacontrol.crt; chown 1001:101 /private/server/aquacontrol.key; chmod 640 /private/server/aquacontrol.key'
  $runnerEnv=Join-Path $repo 'infrastructure/runner/.env.runner'
  if(-not(Test-Path $runnerEnv)){Copy-Item infrastructure/runner/.env.runner.example $runnerEnv}
  Write-Host 'Privados preparados. CA.key NO se copió. Runner NO registrado ni iniciado.'
} finally {
  if($created){& docker rm -f $helper | Out-Null}
  if(Test-Path $keyFile){Remove-Item -LiteralPath $keyFile}
  $key=$null; $resolved=$null
  Pop-Location
}
