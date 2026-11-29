import type { Logger } from 'pino';
import { CanalCourriel } from './canal-courriel.js';
import type { CanalNotification, TypeCanal } from './canal-notification.js';
import { CanalSms } from './canal-sms.js';

/**
 * Patron Fabrique : un seul endroit décide quelle implémentation correspond à un type de canal.
 * Le traitement des événements demande un canal par son type et ignore la classe concrète.
 * Pour passer aux vrais fournisseurs, on modifie seulement cette fabrique.
 */
export class CanalNotificationFactory {
  constructor(private readonly journal: Logger) {}

  creer(type: TypeCanal): CanalNotification {
    switch (type) {
      case 'COURRIEL':
        return new CanalCourriel(this.journal);
      case 'SMS':
        return new CanalSms(this.journal);
      default: {
        // Si un nouveau type est ajouté sans être géré ici, la compilation échoue sur cette ligne.
        const typeInconnu: never = type;
        throw new Error(`Type de canal inconnu : ${String(typeInconnu)}`);
      }
    }
  }
}
