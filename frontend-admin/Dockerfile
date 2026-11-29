# Étape 1 : compilation de l'application Angular.
FROM node:22-alpine AS construction
WORKDIR /app
# Les dépendances sont copiées seules pour profiter du cache des couches Docker.
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npx ng build --configuration production

# Étape 2 : service des fichiers statiques par nginx.
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=construction /app/dist/frontend-admin/browser /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
