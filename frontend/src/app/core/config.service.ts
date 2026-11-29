import { Injectable, signal } from '@angular/core';

/** Configuration lue à l'exécution : la même image Docker sert le mode démo et le mode Keycloak. */
export interface ConfigurationExecution {
  authMode: 'demo' | 'keycloak';
  keycloak: { url: string; realm: string; clientId: string };
}

export const CONFIGURATION_PAR_DEFAUT: ConfigurationExecution = {
  authMode: 'demo',
  keycloak: { url: '/', realm: 'cliniflow', clientId: 'cliniflow-web' },
};

@Injectable({ providedIn: 'root' })
export class ConfigService {
  private readonly _config = signal<ConfigurationExecution>(CONFIGURATION_PAR_DEFAUT);
  readonly config = this._config.asReadonly();

  /** Chargée avant le démarrage ; en cas d'échec, le mode démo s'applique. */
  async charger(): Promise<void> {
    try {
      const reponse = await fetch('/config.json', { cache: 'no-store' });
      if (reponse.ok) {
        this._config.set({ ...CONFIGURATION_PAR_DEFAUT, ...(await reponse.json()) });
      }
    } catch {
      // Configuration absente : on garde les valeurs par défaut.
    }
  }
}
