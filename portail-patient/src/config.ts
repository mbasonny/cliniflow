// Configuration lue à l'exécution dans /config.json : la même image Docker sert le mode
// démo (jeton émis par l'API) et le mode Keycloak, comme l'interface Angular de la démo.
// Sans fichier (par exemple avec `npm run dev`), les valeurs par défaut s'appliquent.

export type ModeAuthentification = 'demo' | 'keycloak';

export interface ConfigurationExecution {
  authMode: ModeAuthentification;
  /** Préfixe des appels d'API. Vide : même origine (relais nginx ou proxy Vite vers /api). */
  apiUrl: string;
  keycloak: { url: string; realm: string; clientId: string };
}

export const CONFIGURATION_PAR_DEFAUT: ConfigurationExecution = {
  authMode: 'demo',
  apiUrl: import.meta.env.VITE_API_URL ?? '',
  keycloak: {
    // En Compose, Keycloak est publié par le nginx de l'interface Angular (port 4303).
    url: import.meta.env.VITE_KEYCLOAK_URL ?? 'http://localhost:4303',
    realm: 'cliniflow',
    clientId: 'cliniflow-portail',
  },
};

let courante: ConfigurationExecution = CONFIGURATION_PAR_DEFAUT;

export function configuration(): ConfigurationExecution {
  return courante;
}

/** Chargée avant le premier rendu ; en cas d'échec, le mode démo s'applique. */
export async function chargerConfiguration(): Promise<ConfigurationExecution> {
  try {
    const reponse = await fetch('/config.json', { cache: 'no-store' });
    const type = reponse.headers.get('Content-Type') ?? '';
    if (reponse.ok && type.includes('json')) {
      const lue = (await reponse.json()) as Partial<ConfigurationExecution>;
      courante = {
        ...CONFIGURATION_PAR_DEFAUT,
        ...lue,
        authMode: lue.authMode === 'keycloak' ? 'keycloak' : 'demo',
        keycloak: { ...CONFIGURATION_PAR_DEFAUT.keycloak, ...lue.keycloak },
      };
    }
  } catch {
    // Configuration absente ou illisible : on garde les valeurs par défaut.
  }
  return courante;
}

/** Réservé aux tests. */
export function reinitialiserConfiguration(): void {
  courante = CONFIGURATION_PAR_DEFAUT;
}
