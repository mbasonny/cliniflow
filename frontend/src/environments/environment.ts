/**
 * Configuration de l'environnement de la console d'administration.
 * Les adresses correspondent au contrat d'API (docs/contrat-api.md).
 */
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8080',
  keycloak: {
    url: 'http://localhost:8180',
    realm: 'cliniflow',
    clientId: 'cliniflow-admin',
  },
} as const;
