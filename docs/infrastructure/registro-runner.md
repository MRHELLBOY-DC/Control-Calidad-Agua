# Registro autorizado del runner — 2 de diciembre de 2026

Se utilizó el token temporal proporcionado por el usuario para registrar `aquacontrol-runner` en `MRHELLBOY-DC/Control-Calidad-Agua`. No se hizo push ni se modificó ninguna rama remota. Las etiquetas configuradas son aquacontrol,docker,deploy, además de las etiquetas Linux/x64/self-hosted automáticas.

## Corrección detectada y aplicada

El primer registro se aceptó, pero los symlinks a bin/ hacían que el listener resolviera su raíz en /opt. El registro no sobrevivía a la recreación. Se sustituyeron por una copia rsync de la distribución al volumen, sin --delete. Se reparó una vez el mismo runner con --replace, conservando un único nombre; el entrypoint normal no reemplaza registros automáticamente.

La identidad y el hash de las credenciales se compararon antes/después de una recreación y permanecieron idénticos. No se publicaron los hashes ni las credenciales. .runner y .credentials tienen modo600 y propietario UID1001. La distribución real y el registro se encuentran en aquacontrol-runner-data; no hay .runner en /opt.

Se retiró RUNNER_TOKEN de .env.runner y se recreó el contenedor. Docker inspect confirmó que no conserva el token temporal en su entorno. El registro persistente usa sus credenciales propias, protegidas en el volumen.

El cambio inicial produjo un conflicto de sesión remota transitorio, resuelto automáticamente a las05:00UTC con “Listening for Jobs”. Se habilitó el manejo de señales oficial RUNNER_MANUALLY_TRAP_SIG y apagado de60s para cerrar sesiones limpiamente durante futuras recreaciones.

## Pendiente

El primer commit/push a main y la ejecución real de CI/CD siguen pendientes de autorización. Registrar y conectar el runner no demuestra todavía un despliegue. Los ocho servicios AquaControl permanecen saludables; no se tocaron volúmenes de datos ni certificados.

## Verificación final

Con el apagado corregido (TERM directo al listener dentro de su sesión), la última recreación completó en1,4segundos, conservó el registro y volvió a conectar con GitHub sin repetir el registro ni solicitar token. La configuración mantiene restart:unless-stopped y el volumen de registro. El runner quedó preparado para escuchar trabajos; no se ejecutó todavía CI/CD porque no se autorizó el primer push.
