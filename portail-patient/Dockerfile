# Étape 1 : compilation de l'application avec Node.js.
FROM node:22-alpine AS build
WORKDIR /app

# Les variables VITE_ sont intégrées au paquet au moment de la compilation.
# Elles se fixent donc avec --build-arg et non au démarrage du conteneur.
ARG VITE_API_URL=http://localhost:8080
ARG VITE_KEYCLOAK_URL=http://localhost:8180
ENV VITE_API_URL=$VITE_API_URL \
    VITE_KEYCLOAK_URL=$VITE_KEYCLOAK_URL

# Copier d'abord les manifestes permet de profiter du cache des couches Docker.
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# Étape 2 : service des fichiers statiques avec nginx, sans Node.js.
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
