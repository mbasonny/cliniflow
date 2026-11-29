/** Contenu utile d'un jeton : même forme pour l'émetteur de démonstration et pour Keycloak. */
export interface ContenuJeton {
  preferred_username?: string;
  name?: string;
  exp?: number;
  patient_id?: number | string;
  realm_access?: { roles?: string[] };
  [cle: string]: unknown;
}

/**
 * Décode la partie centrale d'un JWT (base64url). Aucune vérification de signature :
 * c'est le rôle de l'API. Le portail ne s'en sert que pour l'affichage.
 */
export function decoderJeton(jeton: string): ContenuJeton | null {
  const parties = jeton.split('.');
  if (parties.length !== 3 || !parties[1]) {
    return null;
  }
  try {
    const base64 = parties[1].replace(/-/g, '+').replace(/_/g, '/');
    const complet = base64.padEnd(base64.length + ((4 - (base64.length % 4)) % 4), '=');
    const octets = Uint8Array.from(atob(complet), (c) => c.charCodeAt(0));
    const contenu: unknown = JSON.parse(new TextDecoder().decode(octets));
    return contenu && typeof contenu === 'object' ? (contenu as ContenuJeton) : null;
  } catch {
    return null;
  }
}

/** Vrai si le jeton expire dans moins de margeSecondes (ou n'a pas d'expiration lisible). */
export function jetonExpire(contenu: ContenuJeton | null, maintenant = Date.now(), margeSecondes = 30): boolean {
  if (!contenu?.exp) {
    return true;
  }
  return contenu.exp * 1000 - margeSecondes * 1000 <= maintenant;
}
