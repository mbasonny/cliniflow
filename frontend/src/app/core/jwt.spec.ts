import { decoderJeton, jetonExpire } from './jwt';

/** Fabrique un JWT non signé (la signature n'est jamais vérifiée côté client). */
export function jetonFactice(contenu: object): string {
  const encoder = (o: object) =>
    btoa(String.fromCharCode(...new TextEncoder().encode(JSON.stringify(o))))
      .replace(/\+/g, '-')
      .replace(/\//g, '_')
      .replace(/=+$/, '');
  return `${encoder({ alg: 'RS256' })}.${encoder(contenu)}.signature`;
}

describe('jwt', () => {
  it('décode le contenu base64url, accents compris', () => {
    const contenu = decoderJeton(jetonFactice({ preferred_username: 'medecin.demo', name: 'Claire Martin é', realm_access: { roles: ['MEDECIN'] } }));
    expect(contenu?.preferred_username).toBe('medecin.demo');
    expect(contenu?.name).toBe('Claire Martin é');
    expect(contenu?.realm_access?.roles).toEqual(['MEDECIN']);
  });

  it('renvoie null pour un jeton mal formé', () => {
    expect(decoderJeton('pas-un-jeton')).toBeNull();
    expect(decoderJeton('a.%%%.c')).toBeNull();
  });

  it('considère un jeton expiré avec une marge de sécurité', () => {
    const maintenant = 1_800_000_000_000;
    expect(jetonExpire({ exp: maintenant / 1000 + 3600 }, maintenant)).toBeFalse();
    expect(jetonExpire({ exp: maintenant / 1000 + 10 }, maintenant)).toBeTrue();
    expect(jetonExpire({}, maintenant)).toBeTrue();
    expect(jetonExpire(null, maintenant)).toBeTrue();
  });
});
