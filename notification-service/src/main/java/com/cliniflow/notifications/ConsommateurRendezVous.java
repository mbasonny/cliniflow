package com.cliniflow.notifications;

import com.cliniflow.contrats.RendezVousConfirme;
import com.cliniflow.contrats.Sujets;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Adaptateur d'entrée Kafka : il ne contient aucune logique, tout est délégué au traitement. */
@Component
public class ConsommateurRendezVous {

    private final TraitementNotification traitement;

    public ConsommateurRendezVous(TraitementNotification traitement) {
        this.traitement = traitement;
    }

    @KafkaListener(topics = Sujets.RENDEZVOUS_CONFIRMES, groupId = "notification-service")
    public void recevoir(RendezVousConfirme evenement) {
        traitement.traiter(evenement);
    }
}
