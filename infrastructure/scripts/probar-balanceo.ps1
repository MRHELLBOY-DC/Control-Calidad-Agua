param(
    [int]$Port = 443,
    [int]$Requests = 20,
    [string]$Domain = 'aquacontrol.test',
    [switch]$AllowSingle
)
$ErrorActionPreference = 'Stop'
$repo=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$ca=Join-Path $repo 'infrastructure/certs/ca/ca.crt'
$records = 1..$Requests | ForEach-Object {
    $headers = & curl.exe --noproxy '*' --ssl-revoke-best-effort --max-time 8 -sS -D - -o NUL --resolve "${Domain}:${Port}:127.0.0.1" --cacert $ca -H 'Cache-Control: no-cache' "https://${Domain}:${Port}/"
    if ($LASTEXITCODE -ne 0) { throw "Fallo curl en solicitud $_" }
    $status = ($headers | Select-String '^HTTP/').ToString()
    if ($status -notmatch ' 200 ') { throw "Respuesta inesperada: $status" }
    $line = $headers | Select-String '^X-AquaControl-Instance:'
    if (-not $line) { throw 'Diagnóstico ausente. Habilitar PUBLIC_DIAGNOSTICS=true para esta prueba.' }
    [pscustomobject]@{Solicitud=$_; Estado=200; Instancia=($line.ToString() -replace '^X-AquaControl-Instance:\s*','').Trim()}
}
$records | Format-Table -AutoSize
$groups = @($records | Group-Object Instancia)
$groups | Select-Object Name,Count | Format-Table -AutoSize
if (-not $AllowSingle -and $groups.Count -ne 2) { throw 'No se observaron ambas instancias.' }
