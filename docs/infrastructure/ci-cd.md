# CI/CD de AquaControl

CI comprueba automáticamente cada cambio; CD publica solo cambios que aprobaron CI. Un workflow es el archivo YAML de GitHub Actions; un job es un conjunto de pasos ejecutado en un runner. GitHub-hosted es una máquina temporal administrada por GitHub; self-hosted es un agente bajo nuestro control.

```mermaid
flowchart LR
  Desarrollo --> Commit --> Push[Push autorizado a main]
  Push --> CI[GitHub-hosted: Java, React, MySQL aislado]
  CI -->|éxito y SHA exacto| Gate[Validar repositorio, rama y origen]
  CI -->|fallo| Fin[Sin despliegue]
  Gate --> Runner[Ubuntu Docker separado]
  Runner --> Build[4 imágenes con SHA]
  Build --> Update[Actualizar aplicación, nunca MySQL]
  Update --> Smoke[HTTPS, salud, seguridad, balanceo]
  Smoke -->|éxito| Estado[Registrar versión]
  Smoke -->|fallo compatible| Rollback[Imágenes anteriores]
```

Repositorio autorizado MRHELLBOY-DC/Control-Calidad-Agua. Git local comenzó sin commits y rama master. Se configuró `origin` con la URL proporcionada; no se hicieron commits, push ni registros remotos. Debe prepararse/revisarse el primer commit, establecer main y subirlo con autorización antes de observar una ejecución real.

La cantidad base actual es **421 pruebas**: 100 frontend, 253 Java y 68 integración MySQL. La diferencia respecto a420 es la prueba de cabeceras reenviadas añadida en TLS. Los nuevos contratos CI/CD se contabilizan por separado. E2E navegador y certificados tienen verificaciones independientes; una compilación CI no prueba Google Maps contra Google Cloud.

Ver [resultados reales](pruebas-ci-cd.md), [runner](self-hosted-runner.md), [despliegue](despliegue-continuo.md) y [rollback](rollback.md).
