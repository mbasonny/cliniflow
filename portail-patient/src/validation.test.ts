import { validerCreneau, versDateHeureLocale } from './validation';

// L'instant de référence est fixé pour que les tests ne dépendent pas de l'horloge.
const MAINTENANT = new Date(2026, 9, 28, 10, 0); // 28 octobre 2026 à 10 h, heure locale.

describe('validerCreneau', () => {
  it('accepte un créneau futur pendant les heures d’ouverture', () => {
    expect(validerCreneau({ date: '2026-11-03', heure: '09:30' }, MAINTENANT)).toEqual({});
  });

  it('exige la date et l’heure', () => {
    expect(validerCreneau({ date: '', heure: '' }, MAINTENANT)).toEqual({
      date: 'erreurDateRequise',
      heure: 'erreurHeureRequise',
    });
  });

  it('refuse une date passée', () => {
    expect(validerCreneau({ date: '2026-10-27', heure: '09:00' }, MAINTENANT).date).toBe('erreurDatePassee');
  });

  it('refuse une heure déjà écoulée le jour même', () => {
    expect(validerCreneau({ date: '2026-10-28', heure: '09:00' }, MAINTENANT).date).toBe('erreurDatePassee');
    expect(validerCreneau({ date: '2026-10-28', heure: '14:00' }, MAINTENANT)).toEqual({});
  });

  it.each(['07:59', '16:45', '17:00', '18:00'])('refuse l’heure %s, hors de la plage 8 h à 17 h', (heure) => {
    expect(validerCreneau({ date: '2026-11-03', heure }, MAINTENANT).heure).toBe('erreurHeureHorsPlage');
  });

  it('refuse la fin de semaine, comme la règle des heures d’ouverture de l’API', () => {
    expect(validerCreneau({ date: '2026-10-31', heure: '09:00' }, MAINTENANT).date).toBe('erreurFinDeSemaine');
    expect(validerCreneau({ date: '2026-11-01', heure: '09:00' }, MAINTENANT).date).toBe('erreurFinDeSemaine');
  });

  it.each(['08:00', '12:15', '16:30'])('accepte l’heure limite ou intermédiaire %s', (heure) => {
    expect(validerCreneau({ date: '2026-11-03', heure }, MAINTENANT)).toEqual({});
  });
});

describe('versDateHeureLocale', () => {
  it('produit le format attendu par l’API', () => {
    expect(versDateHeureLocale({ date: '2026-11-03', heure: '09:30' })).toBe('2026-11-03T09:30:00');
  });
});
