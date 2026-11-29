import { prochainJourOuvrable } from './portail.component';

describe('prochainJourOuvrable', () => {
  it('saute la fin de semaine', () => {
    expect(prochainJourOuvrable(new Date(2026, 10, 27))).toBe('2026-11-30'); // vendredi → lundi
    expect(prochainJourOuvrable(new Date(2026, 10, 29))).toBe('2026-11-30'); // dimanche → lundi
    expect(prochainJourOuvrable(new Date(2026, 11, 1))).toBe('2026-12-02'); // mardi → mercredi
  });
});
