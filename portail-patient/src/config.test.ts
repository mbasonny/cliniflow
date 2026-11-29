import { chargerConfiguration, configuration, reinitialiserConfiguration } from './config';
import { json } from './test/utilitaires';

describe('chargerConfiguration', () => {
  afterEach(() => reinitialiserConfiguration());

  it('applique le mode demo et la même origine par défaut', () => {
    expect(configuration()).toMatchObject({ authMode: 'demo', apiUrl: '' });
  });

  it('lit le mode keycloak dans /config.json en gardant les valeurs non fournies', async () => {
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      json({ authMode: 'keycloak', keycloak: { url: 'http://localhost:4303' } }),
    );
    const lue = await chargerConfiguration();
    expect(lue.authMode).toBe('keycloak');
    expect(lue.keycloak).toEqual({ url: 'http://localhost:4303', realm: 'cliniflow', clientId: 'cliniflow-portail' });
  });

  it('reste en mode demo si le fichier est absent (serveur de développement)', async () => {
    // Vite renvoie index.html pour une route inconnue : ce n'est pas du JSON.
    vi.spyOn(globalThis, 'fetch').mockResolvedValue(
      new Response('<!doctype html>', { headers: { 'Content-Type': 'text/html' } }),
    );
    expect((await chargerConfiguration()).authMode).toBe('demo');
  });
});
