proxy_set_header Connection "";
# Borde de confianza: sobrescribir toda identificación enviada por el cliente.
proxy_set_header Host $http_host;
proxy_set_header X-Real-IP $remote_addr;
proxy_set_header X-Forwarded-For $remote_addr;
proxy_set_header X-Forwarded-Proto $scheme;
proxy_set_header X-Forwarded-Host $http_host;
proxy_set_header X-Forwarded-Port $external_https_port;
proxy_set_header Forwarded "";
proxy_set_header X-Service-Key "";
proxy_set_header Range $http_range;
proxy_set_header If-Range $http_if_range;
proxy_connect_timeout 2s;
proxy_read_timeout 65s;
proxy_send_timeout 65s;
# El borde no reintenta ninguna petición; el LB solo recibe GET/HEAD estáticos.
proxy_next_upstream off;
