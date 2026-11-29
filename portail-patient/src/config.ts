// Les valeurs par défaut correspondent aux adresses locales du contrat d'API.
export const config = {
  apiUrl: import.meta.env.VITE_API_URL ?? 'http://localhost:8080',
  keycloakUrl: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:8180',
  keycloakRealm: 'cliniflow',
  keycloakClientId: 'cliniflow-portail',
} as const;
