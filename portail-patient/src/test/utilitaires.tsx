import type { ReactNode } from 'react';
import { AuthContext, type ValeurAuth } from '../auth/AuthProvider';

/** Fabrique un JWT non signé : le portail ne lit que la partie centrale, la signature est vérifiée par l'API. */
export function jetonFactice(claims: Record<string, unknown>): string {
  // Encodage UTF-8 puis base64url, comme le fait l'émetteur de jetons côté serveur.
  const base64url = (texte: string) =>
    btoa(String.fromCharCode(...new TextEncoder().encode(texte)))
      .replace(/\+/g, '-')
      .replace(/\//g, '_')
      .replace(/=+$/, '');
  return `${base64url(JSON.stringify({ alg: 'RS256' }))}.${base64url(JSON.stringify(claims))}.signature`;
}

export const CLAIMS_PATIENT = {
  preferred_username: 'patient.demo',
  name: 'Julie Tremblay',
  patient_id: 1,
  realm_access: { roles: ['PATIENT'] },
  exp: Math.floor(Date.now() / 1000) + 3600,
};

export function json(corps: unknown, status = 200): Response {
  return new Response(JSON.stringify(corps), {
    status,
    headers: { 'Content-Type': status >= 400 ? 'application/problem+json' : 'application/json' },
  });
}

type Gestionnaire = (init: RequestInit | undefined, url: URL) => Response | Promise<Response>;

/**
 * Remplace fetch par un petit routeur : la clé est « MÉTHODE /chemin » (sans la chaîne de requête).
 * Une route inconnue répond 404 pour que le test échoue de façon lisible.
 */
export function simulerApi(routes: Record<string, Gestionnaire>) {
  return vi.spyOn(globalThis, 'fetch').mockImplementation(async (entree, init) => {
    const brute = typeof entree === 'string' ? entree : entree instanceof URL ? entree.href : entree.url;
    const url = new URL(brute, 'http://localhost');
    const cle = `${init?.method ?? 'GET'} ${url.pathname}`;
    const gestionnaire = routes[cle];
    return gestionnaire ? gestionnaire(init, url) : json({ title: 'Introuvable', detail: `Route non simulée : ${cle}` }, 404);
  });
}

/** Session de patient fournie directement aux pages, sans écran de connexion. */
export function AvecSession({ children, valeur }: { children: ReactNode; valeur?: Partial<ValeurAuth> }) {
  const complete: ValeurAuth = {
    nom: 'Julie Tremblay',
    patientId: 1,
    obtenirJeton: async () => 'jeton-test',
    deconnecter: () => undefined,
    ...valeur,
  };
  return <AuthContext.Provider value={complete}>{children}</AuthContext.Provider>;
}
