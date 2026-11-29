import { describe, expect, it } from 'vitest';
import { validerEvenement } from '../src/evenement.js';
import { evenementValide } from './aides.js';

describe('validerEvenement (schéma zod)', () => {
  it('accepte le message d’exemple du contrat', () => {
    const resultat = validerEvenement(Buffer.from(JSON.stringify(evenementValide())));
    expect(resultat.valide).toBe(true);
    if (resultat.valide) {
      expect(resultat.evenement.rendezVousId).toBe(10);
      expect(resultat.evenement.langue).toBe('FR');
    }
  });

  it('accepte un patient qui n’a qu’un courriel', () => {
    const { telephone: _ignore, ...sansTelephone } = evenementValide();
    expect(validerEvenement(JSON.stringify(sansTelephone)).valide).toBe(true);
  });

  it('rejette une langue non prise en charge et un identifiant non UUID', () => {
    const resultat = validerEvenement(
      JSON.stringify({ ...evenementValide(), langue: 'ES', evenementId: 'abc' }),
    );
    expect(resultat.valide).toBe(false);
    if (!resultat.valide) {
      expect(resultat.raison).toContain('langue');
      expect(resultat.raison).toContain('evenementId');
    }
  });

  it('rejette un événement sans aucun moyen de contact', () => {
    const resultat = validerEvenement(
      JSON.stringify({ ...evenementValide(), courriel: null, telephone: null }),
    );
    expect(resultat.valide).toBe(false);
  });

  it('rejette un JSON illisible et un message vide sans lever d’exception', () => {
    expect(validerEvenement('{pas du json')).toEqual({ valide: false, raison: 'JSON illisible' });
    expect(validerEvenement(null)).toEqual({ valide: false, raison: 'Message vide' });
  });

  it('ne recopie jamais la valeur reçue dans la raison du rejet', () => {
    const resultat = validerEvenement(
      JSON.stringify({ ...evenementValide(), courriel: 'pas-un-courriel-secret' }),
    );
    expect(resultat.valide).toBe(false);
    if (!resultat.valide) {
      expect(resultat.raison).not.toContain('pas-un-courriel-secret');
    }
  });
});
