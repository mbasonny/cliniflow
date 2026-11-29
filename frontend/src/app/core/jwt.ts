/** Contenu utile d'un jeton (même forme pour l'émetteur démo et pour Keycloak). */
export interface ContenuJeton {
  preferred_username?: string;
  name?: string;
  exp?: number;
  patient_id?: number;
  realm_access?: { roles?: string[] };
}

/**
 * Décode la partie centrale d'un JWT (base64url). Aucune vérification de signature ici :
 * c'est le rôle de l'API. Le client ne s'en sert que pour l'affichage et la navigation.
 */
export function decoderJeton(jeton: string): ContenuJeton | null {
  const parties = jeton.split('.');
  if (parties.length !== 3) {
    return null;
  }
  try {
    const base64 = parties[1].replace(/-/g, '+').replace(/_/g, '/');
    const complet = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
    const octets = Uint8Array.from(atob(complet), (c) => c.charCodeAt(0));
    return JSON.parse(new TextDecoder().decode(octets)) as ContenuJeton;
  } catch {
    return null;
  }
}

/** Vrai si le jeton expire dans moins de margeSecondes. */
export function jetonExpire(contenu: ContenuJeton | null, maintenant = Date.now(), margeSecondes = 30): boolean {
  if (!contenu?.exp) {
    return true;
  }
  return contenu.exp * 1000 - margeSecondes * 1000 <= maintenant;
}
