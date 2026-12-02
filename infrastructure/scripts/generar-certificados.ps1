[CmdletBinding(SupportsShouldProcess=$true)]
param([switch]$Renovar,[ValidateRange(1,365)][int]$DiasAntes=30,[switch]$RecargarNginx)
$ErrorActionPreference='Stop'
$repo=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$certs=Join-Path $repo 'infrastructure/certs'
function Invoke-DockerChecked([string[]]$DockerArgs) {
    $prior=$ErrorActionPreference; $ErrorActionPreference='Continue'
    try { $messages=& docker @DockerArgs 2>&1; $result=$LASTEXITCODE } finally { $ErrorActionPreference=$prior }
    $messages | ForEach-Object { Write-Host $_ }
    if ($result -ne 0) { throw "Docker/OpenSSL fallo, codigo $result. No se imprime material privado." }
}
function Protect-Folder([string]$Path) {
    $sid=[System.Security.Principal.WindowsIdentity]::GetCurrent().User
    $system=New-Object System.Security.Principal.SecurityIdentifier('S-1-5-18')
    # Modificar solo DACL; no pedir SeSecurityPrivilege para auditoria/SACL.
    if($PSVersionTable.PSEdition -eq 'Core') {
        $acl=[IO.FileSystemAclExtensions]::GetAccessControl([IO.DirectoryInfo]::new($Path),[Security.AccessControl.AccessControlSections]::Access)
    } else { $acl=[IO.Directory]::GetAccessControl($Path,[Security.AccessControl.AccessControlSections]::Access) }
    foreach($entry in @($acl.Access)) { $acl.RemoveAccessRuleSpecific($entry) }
    $acl.SetAccessRuleProtection($true,$false)
    foreach($identity in @($sid,$system)) {
        $rule=New-Object System.Security.AccessControl.FileSystemAccessRule($identity,'FullControl','ContainerInherit,ObjectInherit','None','Allow')
        $acl.AddAccessRule($rule)
    }
    if($PSVersionTable.PSEdition -eq 'Core') {
        [IO.FileSystemAclExtensions]::SetAccessControl([IO.DirectoryInfo]::new($Path),$acl)
    } else { [IO.Directory]::SetAccessControl($Path,$acl) }
}
if (-not $PSCmdlet.ShouldProcess($certs,'Generar/verificar CA local y certificado de servidor mediante Docker')) { return }
foreach($folder in @('ca','server','backups')) {
    $path=Join-Path $certs $folder
    [IO.Directory]::CreateDirectory($path) | Out-Null
    Protect-Folder $path
}
$pass=Join-Path $certs 'ca/.ca-password'
$protectedPass=Join-Path $certs 'ca/.ca-password.dpapi'
$utf8=New-Object System.Text.UTF8Encoding($false)
Push-Location $repo
try {
    Invoke-DockerChecked @('build','-t','agua-openssl:3.24.4','infrastructure/openssl')
    if ((Test-Path -LiteralPath $protectedPass) -and -not(Test-Path -LiteralPath $pass)) {
        $secure=Get-Content -LiteralPath $protectedPass -Raw | ConvertTo-SecureString
        $value=[System.Net.NetworkCredential]::new('', $secure).Password
        [IO.File]::WriteAllText($pass,$value,$utf8)
        $value=$null
    }
    $renewValue=if($Renovar){'true'}else{'false'}
    $shell=Join-Path $repo 'infrastructure/openssl/generar.sh'
    Invoke-DockerChecked @('run','--rm','--network','none','--mount',"type=bind,source=$certs,target=/certs",'--mount',"type=bind,source=$shell,target=/generar.sh,readonly",'--env',"RENEW=$renewValue",'--env',"RENEW_BEFORE_SECONDS=$($DiasAntes*86400)",'--entrypoint','sh','agua-openssl:3.24.4','/generar.sh')
    if($RecargarNginx) {
        Invoke-DockerChecked @('compose','exec','-T','reverse-proxy','nginx','-t')
        Invoke-DockerChecked @('compose','exec','-T','reverse-proxy','nginx','-s','reload')
    }
} finally {
    if(Test-Path -LiteralPath $pass) {
        $plain=[IO.File]::ReadAllText($pass).Trim()
        $encoded=ConvertTo-SecureString $plain -AsPlainText -Force | ConvertFrom-SecureString
        [IO.File]::WriteAllText($protectedPass,$encoded,$utf8)
        $plain=$null
        Remove-Item -LiteralPath $pass
    }
    Pop-Location
}
Write-Host 'CA preservada; clave CA cifrada y frase protegida con DPAPI del usuario. No se instalo confianza ni se modifico hosts.'
