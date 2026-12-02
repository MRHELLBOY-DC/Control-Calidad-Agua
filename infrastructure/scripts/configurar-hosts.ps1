[CmdletBinding(SupportsShouldProcess=$true,ConfirmImpact='High')]
param([switch]$Quitar)
$ErrorActionPreference='Stop'
. (Join-Path $PSScriptRoot 'hosts-common.ps1')
$identity=[Security.Principal.WindowsIdentity]::GetCurrent()
$admin=([Security.Principal.WindowsPrincipal]$identity).IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator)
if(-not $admin -and -not $WhatIfPreference){throw 'Abrir PowerShell como Administrador. El script no eleva permisos automaticamente.'}
$path=Join-Path $env:SystemRoot 'System32/drivers/etc/hosts'
$bytes=[IO.File]::ReadAllBytes($path);$offset=0;$bom=[byte[]]@()
if($bytes.Length -ge 3 -and $bytes[0]-eq239 -and $bytes[1]-eq187 -and $bytes[2]-eq191){$enc=New-Object Text.UTF8Encoding($false);$offset=3;$bom=[byte[]]@(239,187,191)}
elseif($bytes.Length -ge 2 -and $bytes[0]-eq255 -and $bytes[1]-eq254){$enc=[Text.Encoding]::Unicode;$offset=2;$bom=[byte[]]@(255,254)}
elseif($bytes.Length -ge 2 -and $bytes[0]-eq254 -and $bytes[1]-eq255){$enc=[Text.Encoding]::BigEndianUnicode;$offset=2;$bom=[byte[]]@(254,255)}
else{$enc=[Text.Encoding]::GetEncoding(28591)}
$content=$enc.GetString($bytes,$offset,$bytes.Length-$offset)
$plan=Get-AquaHostsPlan -Content $content -Remove:$Quitar
if(-not $plan.Changed){Write-Host 'No se requieren cambios en hosts.';return}
if($PSCmdlet.ShouldProcess($path,'Respaldar y modificar exclusivamente el bloque AquaControl')) {
    $repo=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
    $backup=Join-Path $repo ('infrastructure/certs/windows/hosts-'+(Get-Date -Format yyyyMMddTHHmmss)+'-'+[guid]::NewGuid().ToString('N')+'.bak')
    [IO.Directory]::CreateDirectory((Split-Path $backup -Parent))|Out-Null
    Copy-Item -LiteralPath $path -Destination $backup
    if([Convert]::ToBase64String([IO.File]::ReadAllBytes($path)) -ne [Convert]::ToBase64String($bytes)){throw 'hosts cambio durante la comprobacion. Reintentar despues de revisar.'}
    [IO.File]::WriteAllBytes($path,[byte[]]($bom+$enc.GetBytes($plan.Content)))
    Clear-DnsClientCache
    Write-Host "Hosts actualizado. Copia de seguridad: $backup"
}
