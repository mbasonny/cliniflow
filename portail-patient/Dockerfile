# syntax=docker/dockerfile:1
# Étape 1 : compilation de l'application avec Node.js (vérification TypeScript puis build Vite).
FROM node:22-alpine AS build
WORKDIR /app

# Copier d'abord les manifestes permet de profiter du cache des couches Docker.
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# Étape 2 : service des fichiers statiques avec nginx, sans Node.js. nginx relaie aussi /api vers
# l'API Spring Boot : le navigateur ne voit qu'une origine, donc aucune règle CORS n'est nécessaire.
FROM nginx:1.27-alpine
# Gabarit traité par envsubst au démarrage : l'adresse de l'API change entre Compose et Kubernetes.
COPY nginx.conf /etc/nginx/templates/default.conf.template
ENV NGINX_RESOLVER=127.0.0.11 \
    API_UPSTREAM=http://api:8103 \
    AUTH_MODE=demo \
    KEYCLOAK_URL=http://localhost:4303 \
    KEYCLOAK_REALM=cliniflow \
    KEYCLOAK_CLIENT_ID=cliniflow-portail
# Le mode d'authentification est écrit dans /config.json au démarrage : une seule image pour les deux modes.
COPY docker-entrypoint.d/40-config-execution.sh /docker-entrypoint.d/40-config-execution.sh
RUN chmod +x /docker-entrypoint.d/40-config-execution.sh
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -q -O /dev/null http://127.0.0.1/ || exit 1
