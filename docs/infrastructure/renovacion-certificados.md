# Renovar sin reconstruir el sistema

Ejecutar desde la raíz, conservando CA y contraseña DPAPI bajo el mismo usuario Windows:

```powershell
# Reutiliza un servidor válido por más de30 días; renueva cuando corresponda.
.\infrastructure\scripts\generar-certificados.ps1 -DiasAntes 30 -RecargarNginx
# Renovación forzada controlada para practicar:
.\infrastructure\scripts\generar-certificados.ps1 -Renovar -RecargarNginx
.\infrastructure\scripts\verificar-https.ps1 -SinBuild
```

El script no regenera la CA válida. Si la CA está incompleta, vencida, no se puede descifrar o no cubre otro año, se detiene y requiere revisión manual. No elimina la CA ni sustituye confianza automáticamente.

```mermaid
sequenceDiagram
  participant PS as PowerShell
  participant O as OpenSSL temporal
  participant FS as Archivos host
  participant N as Nginx
  PS->>O: Descifrar contraseña DPAPI solo durante operación
  O->>O: Comprobar CA, crear nueva clave/CSR/certificado
  O->>O: Validar SAN, propósito, firma y clave
  O->>FS: Copia privada anterior en backups
  O->>FS: Actualizar contenido de archivos conservando inodos
  PS->>N: nginx -t
  PS->>N: nginx -s reload
  PS->>PS: Eliminar contraseña temporal
```

Se conservan inodos porque Nginx monta dos archivos individuales: un rename atómico podría dejar el bind mount viendo el archivo viejo. La generación ocurre en staging; solo se copian archivos después de validar. Hay rollback de escritura fallida y copia de seguridad. Los workers continúan usando el certificado cargado hasta la recarga. No cambiar archivos a mano ni usar un despliegue concurrente durante la breve actualización de la pareja.

La renovación ejecutada mantuvo exactamente ca.key/ca.crt y los ocho IDs de contenedor, cambió certificado/clave de servidor, dejó backup y sirvió el nuevo DER después de nginx -t/reload. No se reconstruyó backend, MySQL o frontends por renovar. Los certificados viejo y nuevo fueron válidos bajo la misma CA, por lo que no hay que reinstalar la raíz en Windows.

En caso de error posterior a la copia, los workers previos siguen sirviendo hasta recargar correctamente. Revisar la causa antes de reiniciar. La restauración manual debe copiar el contenido de la pareja key/crt respaldada a sus archivos existentes, validar nginx -t y recargar; no mezclar archivos de dos renovaciones. Nunca eliminar volúmenes para resolver un problema de certificados.
