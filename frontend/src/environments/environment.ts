/**
 * Configuration de compilation. L'API est servie à la même origine que l'application :
 * proxy.conf.json en développement (ng serve), nginx dans le conteneur. Aucun CORS nécessaire.
 * Le mode d'authentification (demo ou keycloak) est lu à l'exécution dans /config.json.
 */
export const environment = {
  production: false,
  apiUrl: '',
} as const;
