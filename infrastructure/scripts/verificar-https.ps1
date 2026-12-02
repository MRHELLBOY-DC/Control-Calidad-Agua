[CmdletBinding()]
param([int]$Port=443,[int]$HttpPort=80,[switch]$RevocacionEstricta,[switch]$SinBuild)
$ErrorActionPreference='Stop'
$repo=Split-Path (Split-Path $PSScriptRoot -Parent) -Parent
$certs=Join-Path $repo 'infrastructure/certs'
$ca=Join-Path $certs 'ca/ca.crt'
$extra=@();if(-not $RevocacionEstricta){$extra=@('--ssl-revoke-best-effort')}
Push-Location $repo
try {
 foreach($domain in @('aquacontrol.test','admin.aquacontrol.test')) {
    $headers=& curl.exe --noproxy '*' @extra --max-time 15 --cacert $ca --resolve "${domain}:${Port}:127.0.0.1" -sS -D - -o NUL "https://${domain}:${Port}/"
    if($LASTEXITCODE -ne 0){throw "Fallo HTTPS validado para $domain. Revisar cadena/nombre/revocacion; nunca usar -k."}
    if(($headers -join "`n") -notmatch 'HTTP/1.1 200'){throw "Estado HTTPS inesperado: $domain"}
    $redirect=& curl.exe --noproxy '*' --max-time 10 -sS -D - -o NUL -H "Host: $domain" "http://127.0.0.1:$HttpPort/ruta?prueba=1"
    $suffix=if($Port -eq443){''}else{":$Port"}
    if(($redirect -join "`n") -notmatch 'HTTP/1.1 308' -or ($redirect -join "`n") -notmatch [regex]::Escape("Location: https://${domain}${suffix}/ruta?prueba=1")){throw "Redireccion incorrecta para $domain"}
    Write-Host "$domain : HTTPS200 con CA verificada; HTTP308 conserva ruta/query."
 }
 if(-not $SinBuild) { & docker build -t agua-openssl:3.24.4 infrastructure/openssl | Out-Host; if($LASTEXITCODE -ne0){throw 'Build OpenSSL fallo'} }
 foreach($domain in @('aquacontrol.test','admin.aquacontrol.test')) {
    & docker run --rm --network none --mount "type=bind,source=$certs,target=/certs,readonly" agua-openssl:3.24.4 verify -CAfile /certs/ca/ca.crt -purpose sslserver -verify_hostname $domain /certs/server/aquacontrol.crt
    if($LASTEXITCODE -ne0){throw "OpenSSL rechazo $domain"}
 }
 & docker run --rm --network none --mount "type=bind,source=$certs,target=/certs,readonly" agua-openssl:3.24.4 x509 -in /certs/server/aquacontrol.crt -noout -subject -issuer -dates -fingerprint -sha256 -ext subjectAltName,extendedKeyUsage,basicConstraints,keyUsage
 if($LASTEXITCODE -ne0){throw 'No se pudo consultar certificado'}
 $public=[Security.Cryptography.X509Certificates.X509Certificate2]::new($ca)
 $sha=[Security.Cryptography.SHA256]::Create()
 $fingerprint=([BitConverter]::ToString($sha.ComputeHash($public.RawData))).Replace('-','')
 Write-Host "Huella SHA256 de CA (DER): $fingerprint"
 Write-Host 'No se modifica hosts ni confianza de Windows. Navegador pendiente hasta instalacion manual autorizada.'
} finally {Pop-Location}
