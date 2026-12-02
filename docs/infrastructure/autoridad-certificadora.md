# Autoridad certificadora local propia

La raíz es **AquaControl Local CA**, RSA 4096, SHA-256,3650 días, CA:TRUE crítico, pathlen 0, KeyCertSign/CRLSign. Emite directamente el servidor; no se necesita intermedia. El servidor RSA 2048 tiene CA:FALSE, KeyUsage DigitalSignature/KeyEncipherment, EKU serverAuth,365 días y SAN raíz+wildcard.

```mermaid
flowchart TB
  CK[ca.key cifrada RSA4096] --> CA[ca.crt autofirmado AquaControl Local CA]
  SK[aquacontrol.key RSA2048] --> CSR[CSR con SAN raíz y wildcard]
  CK -->|Firma SHA256| CERT[aquacontrol.crt serverAuth]
  CSR --> CERT
  CA -->|Confianza pública manual| WIN[Windows CurrentUser Root]
  CERT --> RP[Nginx TLS443]
  SK --> RP
```

## Protección

ca.key está cifrada con AES-256. La contraseña aleatoria se protege con DPAPI del usuario Windows en ca/.ca-password.dpapi. Solo se materializa temporalmente en un archivo con ACL restringida durante generación/renovación y se elimina en finally. Directorios ca/server/backups tienen DACL protegida para el usuario actual y SYSTEM; no se solicita privilegio de auditoría/SACL. En Linux, ca.key es0600 y el servidor640 para UID/GID101 de nginx. La clave de servidor queda sin contraseña para arranque automático, pero restringida por ACL y montaje read-only.

No copiar una CA/contraseña DPAPI a otro equipo esperando que funcione: DPAPI depende del usuario/equipo. Para otra computadora, clonar fuentes y generar una CA nueva. Para resguardar esta CA, conservar de forma segura sus archivos y perfil/recuperación de DPAPI; no compartirlos. La protección no hace seguro un equipo ya comprometido bajo ese mismo usuario.

Confiar una CA autoriza al sistema a aceptar los certificados que firme. Proteger su clave importa porque podría emitir identidades diferentes; la plantilla local no es una restricción criptográfica universal sobre la CA. No instalarla globalmente ni distribuirla como si fuera una CA pública. Eliminar confianza después de la práctica si ya no se necesita.

## Huella

La huella SHA256 se calcula sobre DER del certificado, igual que openssl x509 -fingerprint -sha256. **Get-FileHash sobre el archivo PEM produce un hash diferente** y no debe pasarse como HuellaSHA256. Thumbprint del almacén Windows suele ser SHA1 y también es diferente. Comparar el algoritmo correcto antes de importar.

La huella pública de esta CA está en [verificación](verificacion-https.md); cada computadora generará otra. Scripts/configuración se versionan, certificados/claves/CSR/seriales/DPAPI/backups se ignoran. Se revisó el índice Git: no contiene claves/certificados locales o .env real.

[Instalación y retirada manual en Windows](configuracion-windows.md), [renovación](renovacion-certificados.md).
