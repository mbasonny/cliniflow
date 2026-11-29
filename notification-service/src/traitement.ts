import type { Logger } from 'pino';
import type { CanalNotificationFactory } from './canaux/canal-notification-factory.js';
import type { ResultatEnvoi, TypeCanal } from './canaux/canal-notification.js';
import { validerEvenement } from './evenement.js';
import type { RegistreIdempotence } from './idempotence.js';
import { composerMessage } from './message.js';
import type { Metriques } from './metriques.js';

export type ResultatTraitement =
  | { readonly statut: 'TRAITE'; readonly envois: readonly ResultatEnvoi[] }
  | { readonly statut: 'DOUBLON'; readonly evenementId: string }
  | { readonly statut: 'REJETE'; readonly raison: string };

/**
 * Logique métier d'un message, indépendante de Kafka.
 * Le consommateur Kafka lui passe la valeur brute et décide quoi faire du résultat
 * (par exemple, publier vers le sujet de rejet). Cette séparation rend le traitement testable sans courtier.
 */
export class TraitementEvenement {
  constructor(
    private readonly fabrique: CanalNotificationFactory,
    private readonly registre: RegistreIdempotence,
    private readonly metriques: Metriques,
    private readonly journal: Logger,
  ) {}

  async traiter(valeurBrute: Buffer | string | null | undefined): Promise<ResultatTraitement> {
    const finChrono = this.metriques.dureeTraitement.startTimer();
    const resultat = await this.traiterSansMesure(valeurBrute);
    finChrono({ resultat: resultat.statut });
    return resultat;
  }

  private async traiterSansMesure(
    valeurBrute: Buffer | string | null | undefined,
  ): Promise<ResultatTraitement> {
    const validation = validerEvenement(valeurBrute);
    if (!validation.valide) {
      return { statut: 'REJETE', raison: validation.raison };
    }

    const evenement = validation.evenement;
    const contexte = { evenementId: evenement.evenementId, rendezVousId: evenement.rendezVousId };

    if (this.registre.dejaTraite(evenement.evenementId)) {
      this.journal.info(contexte, 'Événement déjà traité, ignoré (idempotence)');
      return { statut: 'DOUBLON', evenementId: evenement.evenementId };
    }

    const message = composerMessage(evenement);
    const destinations: { type: TypeCanal; destinataire: string }[] = [];
    if (evenement.courriel) {
      destinations.push({ type: 'COURRIEL', destinataire: evenement.courriel });
    }
    if (evenement.telephone) {
      destinations.push({ type: 'SMS', destinataire: evenement.telephone });
    }

    const envois: ResultatEnvoi[] = [];
    for (const destination of destinations) {
      const canal = this.fabrique.creer(destination.type);
      let resultatEnvoi: ResultatEnvoi;
      try {
        resultatEnvoi = await canal.envoyer({
          destinataire: destination.destinataire,
          sujet: message.sujet,
          corps: message.corps,
          ...contexte,
        });
      } catch (erreur) {
        // Un canal en panne ne doit pas empêcher l'autre canal de partir.
        resultatEnvoi = {
          canal: destination.type,
          statut: 'ECHEC',
          erreur: erreur instanceof Error ? erreur.message : String(erreur),
        };
      }
      this.metriques.notificationsEnvoyees.inc({ canal: resultatEnvoi.canal, statut: resultatEnvoi.statut });
      if (resultatEnvoi.statut === 'ECHEC') {
        this.journal.warn({ ...contexte, canal: resultatEnvoi.canal, erreur: resultatEnvoi.erreur }, "Échec d'envoi");
      }
      envois.push(resultatEnvoi);
    }

    const auMoinsUnSucces = envois.some((envoi) => envoi.statut === 'ENVOYE');
    if (!auMoinsUnSucces) {
      return { statut: 'REJETE', raison: "Aucun canal n'a pu envoyer la notification" };
    }

    // On marque l'événement seulement après un envoi réussi, pour qu'une relecture puisse réessayer sinon.
    this.registre.marquerTraite(evenement.evenementId);
    this.journal.info({ ...contexte, canaux: envois.map((envoi) => envoi.canal) }, 'Notification traitée');
    return { statut: 'TRAITE', envois };
  }
}
