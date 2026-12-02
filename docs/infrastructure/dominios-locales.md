# Dominios HTTPS locales

- https://aquacontrol.test
- https://admin.aquacontrol.test

HTTP80 redirige308 a HTTPS443, conservando ruta/query y método. El destino utiliza dos nombres canónicos, no un Host arbitrario. Host desconocido HTTP 421; SNI desconocido en 443 rechaza conexión. El certificado tiene SAN aquacontrol.test y *.aquacontrol.test: cubre raíz y admin, pero no subdominios de segundo nivel. Nginx solo autoriza los dos vhosts, aunque el wildcard cubra otros nombres.

No se configuró resolución Windows automáticamente. Para probar sin hosts ni instalación global:

```powershell
curl.exe --noproxy '*' --ssl-revoke-best-effort --resolve aquacontrol.test:443:127.0.0.1 --cacert infrastructure/certs/ca/ca.crt https://aquacontrol.test/
curl.exe --noproxy '*' --ssl-revoke-best-effort --resolve admin.aquacontrol.test:443:127.0.0.1 --cacert infrastructure/certs/ca/ca.crt https://admin.aquacontrol.test/
```

--resolve cambia el destino de esa solicitud conservando SNI y validación del nombre. --cacert confía en la CA únicamente para ese cliente. En Schannel local se añade revocación best-effort porque no hay CRL/OCSP de esta práctica; no equivale a-k y no omite nombre/firma/fechas. [Detalles y resultado real](verificacion-https.md).

REVERSE_PROXY_HTTP_PORT/HTTPS_PORT permiten alternativas si80/443 están ocupados. Para8443 configurar también PUBLIC_ADMIN_URL=https://admin.aquacontrol.test:8443, reconstruir una vez la imagen pública y usar URL/--resolve con ese puerto. En esta máquina se usaron80/443 y solo localhost. Las comunicaciones entre contenedores siguen por HTTP y DNS Docker.

[Pasos manuales de Windows](configuracion-windows.md), [Google Maps](google-maps.md).
