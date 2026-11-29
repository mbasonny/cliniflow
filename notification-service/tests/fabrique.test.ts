import { describe, expect, it } from 'vitest';
import { CanalCourriel } from '../src/canaux/canal-courriel.js';
import { CanalNotificationFactory } from '../src/canaux/canal-notification-factory.js';
import type { TypeCanal } from '../src/canaux/canal-notification.js';
import { CanalSms } from '../src/canaux/canal-sms.js';
import { journalMuet } from './aides.js';

describe('CanalNotificationFactory', () => {
  const fabrique = new CanalNotificationFactory(journalMuet);

  it('crée un canal courriel pour le type COURRIEL', () => {
    const canal = fabrique.creer('COURRIEL');
    expect(canal).toBeInstanceOf(CanalCourriel);
    expect(canal.type).toBe('COURRIEL');
  });

  it('crée un canal SMS pour le type SMS', () => {
    const canal = fabrique.creer('SMS');
    expect(canal).toBeInstanceOf(CanalSms);
    expect(canal.type).toBe('SMS');
  });

  it('renvoie un résultat ENVOYE pour un envoi simulé', async () => {
    const resultat = await fabrique.creer('SMS').envoyer({
      destinataire: '514-555-0101',
      sujet: 'Sujet',
      corps: 'Corps',
      evenementId: 'e1',
      rendezVousId: 10,
    });
    expect(resultat.statut).toBe('ENVOYE');
    expect(resultat.canal).toBe('SMS');
  });

  it('refuse un type inconnu à l’exécution', () => {
    expect(() => fabrique.creer('PIGEON' as TypeCanal)).toThrow('Type de canal inconnu');
  });
});
