FROM node:24-alpine AS build
WORKDIR /workspace
COPY package.json package-lock.json ./
COPY frontend-admin/package.json frontend-admin/package.json
COPY frontend-public/package.json frontend-public/package.json
RUN npm ci --workspace frontend-public --include-workspace-root
COPY frontend-public frontend-public
ARG VITE_API_URL=/api
ARG VITE_ADMIN_URL=/admin
ARG VITE_GOOGLE_MAPS_MAP_ID=
ARG VITE_COLLECTION_MAX_RECORDS=5000
ENV VITE_API_URL=$VITE_API_URL VITE_ADMIN_URL=$VITE_ADMIN_URL VITE_GOOGLE_MAPS_MAP_ID=$VITE_GOOGLE_MAPS_MAP_ID VITE_COLLECTION_MAX_RECORDS=$VITE_COLLECTION_MAX_RECORDS
# Maps usa una clave de navegador que será visible en JS, restringida por origen/API.
# BuildKit evita incluirla también en ARG e historial de construcción.
RUN --mount=type=secret,id=google_maps_browser_key \
    if [ -f /run/secrets/google_maps_browser_key ]; then \
      export VITE_GOOGLE_MAPS_API_KEY="$(cat /run/secrets/google_maps_browser_key)"; \
    fi; \
    npm run build --workspace frontend-public
FROM nginx:stable-alpine AS runtime
ENV PUBLIC_API_UPSTREAM=http://backend-admin:8080 PUBLIC_DIAGNOSTICS=false PUBLIC_INSTANCE_ID=frontend-public NGINX_ENVSUBST_FILTER=^PUBLIC_
COPY frontend-public/nginx.conf /etc/nginx/templates/default.conf.template
COPY frontend-public/docker/15-validate-public-env.sh /docker-entrypoint.d/15-validate-public-env.sh
RUN chmod +x /docker-entrypoint.d/15-validate-public-env.sh
COPY --from=build /workspace/frontend-public/dist /usr/share/nginx/html
# El proceso Nginx completo se ejecuta sin root. Docker permite bind a 80
# en su namespace de red sin capacidades adicionales.
RUN sed -i '/^user /d' /etc/nginx/nginx.conf \
    && chown -R nginx:nginx /etc/nginx/conf.d /var/cache/nginx /var/log/nginx \
    && touch /var/run/nginx.pid && chown nginx:nginx /var/run/nginx.pid
USER nginx
EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --start-period=3s CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1
