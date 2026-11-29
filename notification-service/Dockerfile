# Étape 1 : compilation TypeScript avec toutes les dépendances.
FROM node:22-alpine AS construction
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY tsconfig.json ./
COPY src ./src
RUN npm run build

# Étape 2 : image d'exécution minimale, sans outils de développement.
FROM node:22-alpine AS execution
ENV NODE_ENV=production \
    PORT=3001 \
    KAFKA_BROKERS=kafka:9092
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev && npm cache clean --force
COPY --from=construction /app/dist ./dist
# L'image officielle fournit l'utilisateur non root « node » (UID 1000).
USER node
EXPOSE 3001
# Node reçoit directement SIGTERM (forme exec, sans npm ni shell), ce qui permet l'arrêt propre.
CMD ["node", "dist/index.js"]
