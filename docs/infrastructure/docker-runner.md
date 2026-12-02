# Docker Desktop y rutas del runner

El motor Docker interpreta bind mounts desde su propio sistema de archivos. `/runner-data/_work` dentro del runner no equivale a una carpeta Windows visible para el motor.

Se utiliza una estrategia de **volúmenes con nombre**: código probado archivado con git archive en `/deploy/releases/SHA`; privados en `/private`; registro y checkout en `/runner-data`. `render-deployment.py` convierte únicamente los bind mounts a los Mountpoint reales obtenidos por `docker volume inspect`. Los contextos de build conservan las rutas locales legibles por el cliente; Nginx recibe rutas resolubles por el motor Linux de Docker Desktop. No hay IPs fijas ni rutas C: interpretadas como Linux.

```mermaid
flowchart TD
  Checkout[Checkout temporal SHA] --> Archive[git archive: solo archivos versionados]
  Archive --> Release[(aquacontrol-deploy/releases/SHA)]
  Release --> Render[Resolver bind paths por Mountpoint]
  Privado[(Privados fuera de Git)] --> Render
  Render --> Nginx[Config versionada + par servidor RO]
  Datos[(mysql_data original)] --> MySQL
  Archivos[(water-files original)] --> FileService
```

`preparar-runner.ps1` inicializa privados de manera explícita; no copia ca.key, no elimina ni renueva certificados originales. `-ActualizarPrivados` sincroniza una renovación/configuración revisada. Los montajes de archivos individuales requieren recrear reverse-proxy tras sincronizar certificados; no basta asumir que una sustitución de inode se reflejó en un montaje anterior. Ejecutar nginx -t y smoke después.

Los volúmenes nuevos del runner no reemplazan `agua-stage2-verificacion_mysql_data` ni `agua-stage2-verificacion_water-files`. El script rechaza modelos que apunten a otros nombres. El renderizado Compose contiene secretos resueltos: permisos600, nunca subirlo como artifact. El volumen de privados y el directorio state requieren backup protegido independiente.

Docker Desktop debe usar contenedores Linux. Se verificó una lectura real de un archivo del volumen mediante un bind a su Mountpoint desde otro contenedor; resultado `daemon-path-ok`.

El proceso de despliegue usa umask077 para proteger el Compose resuelto y su estado.
Solo la extracción del código versionado usa un subshell con umask022: los scripts
copiados por los Dockerfiles deben poder leerse por usuarios de ejecución sin root.
`prepare-nginx-config.py` establece permisos0755 en los directorios y0644 en los
archivos del árbol versionado Nginx antes de recrear servicios: el usuario nginx
puede leerlos mediante los montajes. Los archivos privados permanecen fuera de
ese árbol. Una prueba Linux reproduce directorios0700/archivos0600 y comprueba
la corrección conservando el modo0600 de un archivo privado vecino.
