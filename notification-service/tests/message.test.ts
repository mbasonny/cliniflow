import { describe, expect, it } from 'vitest';
import { composerMessage, instantDuDebut } from '../src/message.js';
import { evenementValide } from './aides.js';

describe('composerMessage', () => {
  it('compose un message en français avec la date au format fr-CA', () => {
    const message = composerMessage(evenementValide({ langue: 'FR' }));
    expect(message.sujet).toBe('CliniFlow : rendez-vous confirmé');
    expect(message.corps).toContain('Bonjour Julie');
    expect(message.corps).toContain('Dre Martin');
    expect(message.corps).toContain('mardi 3 novembre 2026');
    expect(message.corps).toMatch(/9\s?h\s?30/);
  });

  it('compose un message en anglais avec la date au format en-CA', () => {
    const message = composerMessage(evenementValide({ langue: 'EN' }));
    expect(message.sujet).toBe('CliniFlow: appointment confirmed');
    expect(message.corps).toContain('Hello Julie');
    expect(message.corps).toContain('Tuesday, November 3, 2026');
    expect(message.corps).toMatch(/9:30\s?a\.m\./);
  });

  it('est une fonction pure : même entrée, même sortie', () => {
    const evenement = evenementValide();
    expect(composerMessage(evenement)).toEqual(composerMessage(evenement));
  });

  it('respecte une date déjà exprimée en UTC', () => {
    // 14 h 30 UTC le 3 novembre correspond à 9 h 30 à Toronto (heure normale de l'Est, UTC-5).
    const message = composerMessage(evenementValide({ langue: 'EN', debut: '2026-11-03T14:30:00Z' }));
    expect(message.corps).toMatch(/9:30\s?a\.m\./);
  });
});

describe('instantDuDebut', () => {
  it('interprète une heure locale dans le fuseau America/Toronto, heure normale', () => {
    expect(instantDuDebut('2026-11-03T09:30:00').toISOString()).toBe('2026-11-03T14:30:00.000Z');
  });

  it('interprète une heure locale dans le fuseau America/Toronto, heure avancée', () => {
    expect(instantDuDebut('2026-07-15T09:30:00').toISOString()).toBe('2026-07-15T13:30:00.000Z');
  });
});
