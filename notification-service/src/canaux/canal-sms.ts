import { randomUUID } from 'node:crypto';
import type { Logger } from 'pino';
import { masquerTelephone } from '../journal.js';
import type { CanalNotification, MessageNotification, ResultatEnvoi } from './canal-notification.js';

/**
 * Canal SMS simulé : il journalise l'envoi sans rien transmettre.
 * En production, cette classe appellerait l'API Messages de Twilio
 * après avoir normalisé le numéro au format E.164 (+15145550101).
 */
export class CanalSms implements CanalNotification {
  readonly type = 'SMS' as const;

  constructor(private readonly journal: Logger) {}

  envoyer(message: MessageNotification): Promise<ResultatEnvoi> {
    const identifiantFournisseur = `simule-sms-${randomUUID()}`;
    this.journal.info(
      {
        evenementId: message.evenementId,
        rendezVousId: message.rendezVousId,
        canal: this.type,
        destinataire: masquerTelephone(message.destinataire),
        longueur: message.corps.length,
        identifiantFournisseur,
      },
      'SMS simulé envoyé',
    );
    return Promise.resolve({ canal: this.type, statut: 'ENVOYE', identifiantFournisseur });
  }
}
