import { describe, expect, it } from 'vitest';
import type { CanalNotificationFactory } from '../src/canaux/canal-notification-factory.js';
import { CanalNotificationFactory as Fabrique } from '../src/canaux/canal-notification-factory.js';
import type { CanalNotification, MessageNotification, TypeCanal } from '../src/canaux/canal-notification.js';
import { RegistreIdempotenceMemoire } from '../src/idempotence.js';
import { creerMetriques } from '../src/metriques.js';
import { TraitementEvenement } from '../src/traitement.js';
import { evenementValide, journalMuet } from './aides.js';

/** Fabrique espionne : enregistre chaque envoi au lieu de le transmettre. */
function fabriqueEspionne(envois: { type: TypeCanal; message: MessageNotification }[]): CanalNotificationFactory {
  const reelle = new Fabrique(journalMuet);
  return {
    creer(type: TypeCanal): CanalNotification {
      const canal = reelle.creer(type);
      return {
        type,
        envoyer: (message) => {
          envois.push({ type, message });
          return canal.envoyer(message);
        },
      };
    },
  } as CanalNotificationFactory;
}

describe('RegistreIdempotenceMemoire', () => {
  it('reconnaît un identifiant déjà traité', () => {
    const registre = new RegistreIdempotenceMemoire();
    expect(registre.dejaTraite('a')).toBe(false);
    registre.marquerTraite('a');
    expect(registre.dejaTraite('a')).toBe(true);
  });

  it('retire les plus anciens identifiants au-delà de la taille maximale', () => {
    const registre = new RegistreIdempotenceMemoire(2);
    registre.marquerTraite('a');
    registre.marquerTraite('b');
    registre.marquerTraite('c');
    expect(registre.taille).toBe(2);
    expect(registre.dejaTraite('a')).toBe(false);
    expect(registre.dejaTraite('c')).toBe(true);
  });
});

describe('TraitementEvenement et idempotence', () => {
  it('envoie par courriel et par SMS, puis ignore la relecture du même événement', async () => {
    const envois: { type: TypeCanal; message: MessageNotification }[] = [];
    const metriques = creerMetriques('test', false);
    const traitement = new TraitementEvenement(
      fabriqueEspionne(envois),
      new RegistreIdempotenceMemoire(),
      metriques,
      journalMuet,
    );
    const valeur = Buffer.from(JSON.stringify(evenementValide()));

    const premier = await traitement.traiter(valeur);
    expect(premier.statut).toBe('TRAITE');
    expect(envois.map((envoi) => envoi.type)).toEqual(['COURRIEL', 'SMS']);

    const second = await traitement.traiter(valeur);
    expect(second.statut).toBe('DOUBLON');
    expect(envois).toHaveLength(2);

    const texteMetriques = await metriques.registre.metrics();
    expect(texteMetriques).toContain('notifications_envoyees_total{canal="COURRIEL",statut="ENVOYE",service="test"} 1');
    expect(texteMetriques).toContain('traitement_evenement_secondes_count{service="test",resultat="DOUBLON"} 1');
  });

  it('n’utilise que le SMS quand le courriel est absent', async () => {
    const envois: { type: TypeCanal; message: MessageNotification }[] = [];
    const traitement = new TraitementEvenement(
      fabriqueEspionne(envois),
      new RegistreIdempotenceMemoire(),
      creerMetriques('test', false),
      journalMuet,
    );
    const resultat = await traitement.traiter(JSON.stringify(evenementValide({ courriel: null })));
    expect(resultat.statut).toBe('TRAITE');
    expect(envois.map((envoi) => envoi.type)).toEqual(['SMS']);
  });

  it('renvoie REJETE pour un message invalide, sans lever d’exception', async () => {
    const traitement = new TraitementEvenement(
      new Fabrique(journalMuet),
      new RegistreIdempotenceMemoire(),
      creerMetriques('test', false),
      journalMuet,
    );
    const resultat = await traitement.traiter('{"evenementId": 42}');
    expect(resultat.statut).toBe('REJETE');
  });
});
