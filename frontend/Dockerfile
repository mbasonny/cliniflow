# syntax=docker/dockerfile:1
# Étape 1 : compilation de l'application Angular.
FROM node:22-alpine AS construction
WORKDIR /app
# Les dépendances sont copiées seules pour profiter du cache des couches Docker.
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
RUN npx ng build --configuration production

# Étape 2 : fichiers statiques servis par nginx, qui relaie aussi l'API (même origine, pas de CORS).
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY docker-entrypoint.d/40-config-execution.sh /docker-entrypoint.d/40-config-execution.sh
RUN chmod +x /docker-entrypoint.d/40-config-execution.sh
COPY --from=construction /app/dist/cliniflow-web/browser /usr/share/nginx/html
EXPOSE 80
HEALTHCHECK --interval=10s --timeout=3s --retries=5 CMD wget -q -O /dev/null http://127.0.0.1/ || exit 1
