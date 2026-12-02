$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'hosts-common.ps1')
$original="127.0.0.1 localhost`r`n10.0.0.2 recurso-ajeno.test`r`n# comentario existente`r`n"
$plan=Get-AquaHostsPlan $original
if(-not $plan.Changed -or -not $plan.Content.StartsWith($original)){throw 'No conserva contenido original'}
if((Get-AquaHostsPlan $plan.Content).Changed){throw 'No es idempotente'}
$removed=Get-AquaHostsPlan $plan.Content -Remove
if($removed.Content -cne $original){throw 'No restaura exclusivamente su bloque'}
if((Get-AquaHostsPlan $original -Remove).Changed){throw 'Modifica entradas ajenas'}
$existing="127.0.0.1 aquacontrol.test admin.aquacontrol.test`n"
if((Get-AquaHostsPlan $existing).Changed){throw 'Duplica entradas existentes'}
try {Get-AquaHostsPlan '10.0.0.4 aquacontrol.test' | Out-Null;throw 'No detecto conflicto'} catch {if($_ -notmatch 'Conflicto hosts'){throw}}
try {Get-AquaHostsPlan ($plan.Content.Replace('127.0.0.1 aquacontrol.test','10.0.0.9 aquacontrol.test')) -Remove|Out-Null;throw 'Borra bloque editado'} catch {if($_ -notmatch 'Bloque AquaControl editado'){throw}}
$noEof='127.0.0.1 localhost'
if((Get-AquaHostsPlan (Get-AquaHostsPlan $noEof).Content -Remove).Content -cne $noEof){throw 'Cambio EOF'}
Write-Host '8 comprobaciones hosts aprobadas usando cadenas aisladas; hosts real no modificado.'
