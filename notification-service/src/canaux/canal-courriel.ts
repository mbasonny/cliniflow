import { randomUUID } from 'node:crypto';
import type { Logger } from 'pino';
import { masquerCourriel } from '../journal.js';
import type { CanalNotification, MessageNotification, ResultatEnvoi } from './canal-notification.js';

/**
 * Canal courriel simulé : il journalise l'envoi sans rien transmettre.
 * En production, cette classe appellerait l'API transactionnelle de Brevo
 * (clé lue dans un secret Kubernetes, jamais dans le code).
 */
export class CanalCourriel implements CanalNotification {
  readonly type = 'COURRIEL' as const;

  constructor(private readonly journal: Logger) {}

  envoyer(message: MessageNotification): Promise<ResultatEnvoi> {
    const identifiantFournisseur = `simule-courriel-${randomUUID()}`;
    this.journal.info(
      {
        evenementId: message.evenementId,
        rendezVousId: message.rendezVousId,
        canal: this.type,
        destinataire: masquerCourriel(message.destinataire),
        sujet: message.sujet,
        identifiantFournisseur,
      },
      'Courriel simulé envoyé',
    );
    return Promise.resolve({ canal: this.type, statut: 'ENVOYE', identifiantFournisseur });
  }
}
