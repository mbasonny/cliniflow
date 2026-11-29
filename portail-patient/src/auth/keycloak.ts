import Keycloak from 'keycloak-js';
import { config } from '../config';

// Une seule instance Keycloak pour toute l'application, car keycloak-js
// refuse d'être initialisé deux fois.
export const keycloak = new Keycloak({
  url: config.keycloakUrl,
  realm: config.keycloakRealm,
  clientId: config.keycloakClientId,
});
