import { decoderJeton, jetonExpire } from './jwt';
import { jetonFactice } from '../test/utilitaires';

describe('decoderJeton', () => {
  it('lit les claims d’un JWT, y compris les caractères accentués', () => {
    const contenu = decoderJeton(jetonFactice({ name: 'Hélène Côté', patient_id: 3 }));
    expect(contenu).toMatchObject({ name: 'Hélène Côté', patient_id: 3 });
  });

  it('renvoie null pour une valeur qui n’est pas un JWT', () => {
    expect(decoderJeton('pas-un-jeton')).toBeNull();
    expect(decoderJeton('a.%%%.c')).toBeNull();
  });
});

describe('jetonExpire', () => {
  const maintenant = Date.UTC(2026, 10, 3, 14, 0);

  it('tient compte de la marge de sécurité', () => {
    const exp = maintenant / 1000 + 20;
    expect(jetonExpire({ exp }, maintenant, 0)).toBe(false);
    expect(jetonExpire({ exp }, maintenant, 30)).toBe(true);
  });

  it('considère expiré un jeton sans date d’expiration', () => {
    expect(jetonExpire({}, maintenant)).toBe(true);
    expect(jetonExpire(null, maintenant)).toBe(true);
  });
});
