# Configuración Windows pendiente de autorización manual

> Actualización posterior autorizada por el usuario: se agregó el bloque AquaControl a hosts con copia de seguridad y se instaló únicamente ca.crt en CurrentUser Root, verificando la huella. Ambos dominios resuelven normalmente a127.0.0.1 y responden HTTPS200 sin --resolve/--cacert. Edge aceptó ambos certificados sin excepciones TLS. Maps HTTPS, login y selección de coordenadas pasaron; no se observaron solicitudes HTTP ni avisos de contenido mixto en ese recorrido. No se modificó Google Cloud ni LocalMachine Root. Los pendientes de confianza/resolución que se describen más abajo corresponden al estado anterior a esta autorización.

**No se modificó hosts ni se instaló la CA.** Se ejecutaron -WhatIf y pruebas aisladas del plan de hosts. La comprobación estricta de Edge devolvió ERR_CERT_AUTHORITY_INVALID, esperado mientras no se confíe en la CA; no se usó ignoreHTTPSErrors ni flags de certificados inseguros.

## 1. Resolución de dominios

Abrir PowerShell **como Administrador**, ubicarse en la raíz del proyecto y ejecutar manualmente:

```powershell
.\infrastructure\scripts\configurar-hosts.ps1 -WhatIf
.\infrastructure\scripts\configurar-hosts.ps1
```

Solicita confirmación, respalda el archivo hosts antes de escribir y agrega únicamente un bloque marcado AquaControl para los nombres que falten. Conserva todos los registros ajenos y su codificación, evita duplicados y rechaza IPs conflictivas. Si se editó su bloque o hay marcadores ambiguos, no elimina contenido y pide revisión. Entradas:

```text
127.0.0.1 aquacontrol.test
127.0.0.1 admin.aquacontrol.test
```

Las copias quedan en certs/windows ignorado. Se limpia la caché DNS después de un cambio. Para quitar **solo su bloque**, conservando entradas anteriores y cambios ajenos:

```powershell
.\infrastructure\scripts\configurar-hosts.ps1 -Quitar
```

No editar manualmente ese bloque si se pretende retirarlo automáticamente después; el script se negará a borrar un bloque alterado. No restaura toda una copia antigua sobre cambios posteriores del usuario.

## 2. Confianza del usuario actual

En PowerShell del usuario que utilizará el navegador, copiar la huella SHA256 mostrada por generar/verificar, compararla y ejecutar manualmente:

```powershell
.\infrastructure\scripts\instalar-ca.ps1 -HuellaSHA256 'HUELLA_SHA256_DE_TU_CA' -WhatIf
.\infrastructure\scripts\instalar-ca.ps1 -HuellaSHA256 'HUELLA_SHA256_DE_TU_CA'
```

Se importa exclusivamente ca.crt en Cert:\CurrentUser\Root. No se importa ca.key ni el certificado del servidor como raíz. El script valida huella, CN, CA:TRUE, autofirma aparente por sujeto/emisor y periodo; la firma/cadena ya se comprueban con OpenSSL. No duplica el certificado. Cerrar y abrir el navegador.

Alternativa de equipo completo, solo si la necesita otro usuario: abrir PowerShell elevado y usar -Almacen LocalMachine; amplía la confianza a todos los usuarios, por lo que CurrentUser es preferible. [Import-Certificate oficial](https://learn.microsoft.com/en-us/powershell/module/pki/import-certificate).

## Administrador de certificados

Ejecutar certmgr.msc para usuario actual; ir a Entidades de certificación raíz de confianza / Certificados / Todas las tareas / Importar, seleccionar únicamente infrastructure/certs/ca/ca.crt y confirmar el destino. certlm.msc administra equipo local y requiere permisos apropiados. Revisar sujeto, emisor y huella antes de aceptar.

Para retirar la misma CA desde PowerShell:

```powershell
.\infrastructure\scripts\instalar-ca.ps1 -HuellaSHA256 'HUELLA_SHA256_DE_TU_CA' -Quitar
```

Usar el mismo Almacen con el que se instaló. Solo elimina el certificado con esa huella; no todas las raíces que coincidan por nombre. Conservar ca.crt público hasta completar la retirada. En GUI eliminar únicamente esa raíz tras comprobar su identidad.

## Firefox

Firefox reciente en Windows puede utilizar las raíces del sistema. Revisar Preferencias / Privacidad y seguridad / opción para confiar en raíces de terceros instaladas o security.enterprise_roots.enabled=true, reiniciar. Si el perfil utiliza un almacén independiente, importar manualmente ca.crt en Autoridades para identificar sitios web. No desactivar la validación TLS. [Procedimiento oficial Mozilla](https://support.mozilla.org/en-US/kb/setting-certificate-authorities-firefox).

## 3. Validar después

```powershell
Resolve-DnsName aquacontrol.test
Resolve-DnsName admin.aquacontrol.test
node frontend-public/e2e/verificar-https-browser.mjs
# Para E2E completo: Node debe confiar en esta CA solo dentro del proceso de pruebas.
$env:NODE_EXTRA_CA_CERTS=(Resolve-Path infrastructure/certs/ca/ca.crt).Path
$env:E2E_PROXY_URL='https://127.0.0.1'
$env:E2E_ADMIN_URL='https://admin.aquacontrol.test'
$env:E2E_PUBLIC_URL='https://aquacontrol.test'
$env:E2E_ENV_FILE='.env'
npm run test:e2e --workspace frontend-public
node frontend-public/e2e/proxy-maps.mjs
```

Abrir ambos dominios HTTPS y verificar candado/certificado, login, mapas, medios y consola sin contenido mixto. NODE_EXTRA_CA_CERTS no instala raíces en Windows y no desactiva validación; la resolución temporal de pruebas tampoco edita hosts. La navegación completa queda pendiente hasta realizar los dos pasos manuales anteriores.

Si PowerShell bloquea scripts locales por su política, invocar el archivo concreto con `powershell -NoProfile -ExecutionPolicy Bypass -File RUTA_DEL_SCRIPT` y sus parámetros. El cambio aplica solo a ese proceso; no cambiar la política global del equipo. La confirmación del script y la autorización de confianza siguen vigentes.


Verificación posterior completa en navegador HTTPS: [resultados de la prueba integral](verificacion-integral-https.md). El pendiente de recorrido visual indicado históricamente queda resuelto.
