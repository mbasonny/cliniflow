package com.cliniflow.notifications;

import com.cliniflow.contrats.NotificationEnvoyee;
import com.cliniflow.contrats.Sujets;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

/** Publie chaque compte rendu d'envoi pour que l'API alimente le journal des avis. */
@Component
public class PublicateurComptesRendus {

    private final KafkaTemplate<String, Object> kafka;

    public PublicateurComptesRendus(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    public void publier(NotificationEnvoyee compteRendu) {
        kafka.send(Sujets.NOTIFICATIONS_ENVOYEES, String.valueOf(compteRendu.rendezVousId()), compteRendu);
    }
}
