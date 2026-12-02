# AquaControl — portal público

React/TypeScript con catálogo, Google Maps, publicaciones, historia y estadísticas, sin autenticación y solo lectura. Google Maps sustituye OpenStreetMap por instrucción del usuario.

Desde raíz: npm ci y npm run dev:public. Configurar .env.local a partir de .env.example; jamás incluir secretos internos en VITE. Ver [guía](../docs/frontend/frontend-public.md), [rutas](../docs/frontend/rutas-publicas.md), [mapa](../docs/frontend/mapa-interactivo.md), [resultados](../docs/frontend/visualizacion-resultados.md) y [verificación](../docs/frontend/verificacion-publica.md).

Docker multistage, SPA, healthz y diagnóstico opcional de instancia; misma imagen para todas las réplicas. No hay balanceador ni proxy principal en esta etapa.
