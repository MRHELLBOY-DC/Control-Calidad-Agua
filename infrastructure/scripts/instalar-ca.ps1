[CmdletBinding(SupportsShouldProcess=$true,ConfirmImpact='High')]
param([Parameter(Mandatory=$true)][string]$HuellaSHA256,[ValidateSet('CurrentUser','LocalMachine')][string]$Almacen='CurrentUser',[switch]$Quitar)
$ErrorActionPreference='Stop'
$repo=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$path=Join-Path $repo 'infrastructure/certs/ca/ca.crt'
$text=[IO.File]::ReadAllText($path)
if($text -match 'PRIVATE KEY' -or ([regex]::Matches($text,'BEGIN CERTIFICATE')).Count -ne 1){throw 'Se admite exclusivamente un certificado publico CA.'}
$cert=[Security.Cryptography.X509Certificates.X509Certificate2]::new($path)
$sha=[Security.Cryptography.SHA256]::Create()
$actual=([BitConverter]::ToString($sha.ComputeHash($cert.RawData))).Replace('-','')
if(($HuellaSHA256 -replace '[:\s-]','').ToUpperInvariant() -ne $actual){throw 'La huella SHA256 no coincide. No se instala ni elimina nada.'}
$constraints=$cert.Extensions | Where-Object {$_.Oid.Value -eq '2.5.29.19'}
if(-not $constraints.CertificateAuthority -or $cert.HasPrivateKey -or $cert.Subject -ne $cert.Issuer -or $cert.GetNameInfo('SimpleName',$false) -ne 'AquaControl Local CA'){throw 'No es la CA raiz publica esperada.'}
if($cert.NotAfter -lt (Get-Date) -or $cert.NotBefore -gt (Get-Date)){throw 'CA fuera de su periodo de validez.'}
if($Almacen -eq 'LocalMachine') {
    $principal=[Security.Principal.WindowsPrincipal][Security.Principal.WindowsIdentity]::GetCurrent()
    if(-not $principal.IsInRole([Security.Principal.WindowsBuiltInRole]::Administrator) -and -not $WhatIfPreference){throw 'LocalMachine requiere PowerShell como Administrador.'}
}
$store="Cert:\$Almacen\Root";$target=Join-Path $store $cert.Thumbprint
Write-Host "CA: $($cert.Subject); SHA256: $actual; destino: $store"
if($Quitar) {
    if((Test-Path -LiteralPath $target) -and $PSCmdlet.ShouldProcess($target,'Eliminar exclusivamente esta CA local')){Remove-Item -LiteralPath $target}
} elseif(-not(Test-Path -LiteralPath $target)) {
    if($PSCmdlet.ShouldProcess($store,'Confiar en AquaControl Local CA; permite validar certificados firmados por esta autoridad')) {
        Import-Certificate -FilePath $path -CertStoreLocation $store | Out-Null
        Write-Host 'CA publica instalada. Reiniciar navegadores abiertos.'
    }
} else {Write-Host 'La CA ya esta instalada; no se duplica.'}
