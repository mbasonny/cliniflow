package com.cliniflow.notifications.canaux;

import com.cliniflow.contrats.Canal;

/**
 * Port de sortie vers un fournisseur d'envoi. En production : Amazon SES ou SendGrid pour le courriel,
 * Twilio ou Amazon SNS pour le SMS. Une implémentation ne lève pas d'exception pour un refus du fournisseur :
 * elle renvoie un ResultatEnvoi en ECHEC, pour que l'autre canal puisse partir quand même.
 */
public interface CanalNotification {

    Canal type();

    ResultatEnvoi envoyer(MessageNotification message);
}
