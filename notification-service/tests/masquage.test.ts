import { Writable } from 'node:stream';
import { describe, expect, it } from 'vitest';
import { creerJournal, masquerCourriel, masquerTelephone } from '../src/journal.js';

describe('masquage des renseignements personnels', () => {
  it('masque un courriel en gardant la première lettre et le domaine', () => {
    expect(masquerCourriel('julie.tremblay@example.com')).toBe('j***@example.com');
  });

  it('masque complètement un courriel mal formé', () => {
    expect(masquerCourriel('sans-arobase')).toBe('***');
  });

  it('masque un téléphone en gardant les quatre derniers chiffres', () => {
    expect(masquerTelephone('514-555-0101')).toBe('***-***-0101');
    expect(masquerTelephone('+1 (514) 555-0101')).toBe('***-***-0101');
  });

  it('masque complètement un téléphone trop court', () => {
    expect(masquerTelephone('12')).toBe('***');
  });

  it('les règles redact de pino suppriment un courriel journalisé par erreur', () => {
    const lignes: string[] = [];
    const sortie = new Writable({
      write(morceau: Buffer, _encodage, suite) {
        lignes.push(morceau.toString());
        suite();
      },
    });
    const journal = creerJournal('notification-service', 'info', sortie);
    journal.info({ evenement: { courriel: 'julie.tremblay@example.com', telephone: '514-555-0101' } }, 'test');
    const texte = lignes.join('');
    expect(texte).not.toContain('julie.tremblay@example.com');
    expect(texte).not.toContain('514-555-0101');
    expect(texte).toContain('[MASQUE]');
    expect(JSON.parse(texte)).toMatchObject({ service: 'notification-service', niveau: 'info' });
  });
});
