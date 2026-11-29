/**
 * Contrat commun à tous les canaux d'envoi. Le reste du service ne connaît que cette interface,
 * ce qui permet d'ajouter un canal (notification mobile, par exemple) sans toucher au traitement.
 */
export type TypeCanal = 'COURRIEL' | 'SMS';

export interface MessageNotification {
  readonly destinataire: string;
  readonly sujet: string;
  readonly corps: string;
  readonly evenementId: string;
  readonly rendezVousId: number;
}

export type ResultatEnvoi =
  | {
      readonly canal: TypeCanal;
      readonly statut: 'ENVOYE';
      readonly identifiantFournisseur: string;
    }
  | {
      readonly canal: TypeCanal;
      readonly statut: 'ECHEC';
      readonly erreur: string;
    };

export interface CanalNotification {
  readonly type: TypeCanal;
  envoyer(message: MessageNotification): Promise<ResultatEnvoi>;
}
