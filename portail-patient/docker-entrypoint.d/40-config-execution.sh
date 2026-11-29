#!/bin/sh
# Écrit /config.json à partir des variables d'environnement : la même image sert le mode démo et le mode Keycloak.
set -eu
cat > /usr/share/nginx/html/config.json <<JSON
{
  "authMode": "${AUTH_MODE:-demo}",
  "keycloak": {
    "url": "${KEYCLOAK_URL:-http://localhost:4303}",
    "realm": "${KEYCLOAK_REALM:-cliniflow}",
    "clientId": "${KEYCLOAK_CLIENT_ID:-cliniflow-portail}"
  }
}
JSON
echo "config.json : authMode=${AUTH_MODE:-demo}"
