FROM node:24-alpine AS build
WORKDIR /workspace
COPY package.json package-lock.json ./
COPY frontend-admin/package.json frontend-admin/package.json
COPY frontend-public/package.json frontend-public/package.json
RUN npm ci --workspace frontend-admin --include-workspace-root
COPY frontend-admin frontend-admin
ARG VITE_API_URL=/api
ARG VITE_GOOGLE_MAPS_MAP_ID=
ARG VITE_FILE_MAX_IMAGE_BYTES=10485760
ARG VITE_FILE_MAX_VIDEO_BYTES=104857600
ENV VITE_API_URL=$VITE_API_URL VITE_GOOGLE_MAPS_MAP_ID=$VITE_GOOGLE_MAPS_MAP_ID VITE_FILE_MAX_IMAGE_BYTES=$VITE_FILE_MAX_IMAGE_BYTES VITE_FILE_MAX_VIDEO_BYTES=$VITE_FILE_MAX_VIDEO_BYTES
# La clave de navegador puede entregarse al build sin incluirla en ARG/historial.
# Si se configura, seguirá siendo visible en el JS generado, como exige Google Maps.
RUN --mount=type=secret,id=google_maps_browser_key \
    if [ -f /run/secrets/google_maps_browser_key ]; then \
      export VITE_GOOGLE_MAPS_API_KEY="$(cat /run/secrets/google_maps_browser_key)"; \
    fi; \
    npm run build --workspace frontend-admin
FROM nginx:stable-alpine AS runtime
ENV ADMIN_API_UPSTREAM=http://backend-admin:8080 ADMIN_MAX_REQUEST_SIZE=101MB NGINX_ENVSUBST_FILTER=^ADMIN_
COPY frontend-admin/nginx.conf /etc/nginx/templates/default.conf.template
COPY frontend-admin/docker/15-validate-admin-env.envsh /docker-entrypoint.d/15-validate-admin-env.envsh
RUN chmod +x /docker-entrypoint.d/15-validate-admin-env.envsh
COPY --from=build /workspace/frontend-admin/dist /usr/share/nginx/html
# El proceso Nginx completo se ejecuta sin root. Docker permite bind a 80
# en su namespace de red sin capacidades adicionales.
RUN sed -i '/^user /d' /etc/nginx/nginx.conf \
    && chown -R nginx:nginx /etc/nginx/conf.d /var/cache/nginx /var/log/nginx \
    && touch /var/run/nginx.pid && chown nginx:nginx /var/run/nginx.pid
USER nginx
EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --start-period=10s --retries=6 CMD wget -q -O /dev/null http://127.0.0.1/healthz || exit 1
