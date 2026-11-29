import { couleurNiveau, couleurTexteNiveau, libelleOrientation } from './triage';

describe('Fonctions pures du triage', () => {
  it('associe une couleur distincte à chacun des cinq niveaux', () => {
    const couleurs = [1, 2, 3, 4, 5].map(couleurNiveau);
    expect(couleurNiveau(1)).toBe('#1d4ed8');
    expect(couleurNiveau(2)).toBe('#dc2626');
    expect(new Set(couleurs).size).toBe(5);
  });

  it('renvoie du gris pour un niveau inconnu', () => {
    expect(couleurNiveau(0)).toBe('#6b7280');
    expect(couleurNiveau(9)).toBe('#6b7280');
  });

  it('choisit un texte foncé sur les fonds clairs', () => {
    expect(couleurTexteNiveau(5)).toBe('#111827');
    expect(couleurTexteNiveau(2)).toBe('#ffffff');
  });

  it("traduit l'orientation en consigne lisible", () => {
    expect(libelleOrientation('APPEL_911')).toContain('9-1-1');
    expect(libelleOrientation('AUTOSOINS')).toContain('Autosoins');
  });
});
