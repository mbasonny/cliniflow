package com.cliniflow.avis;

import com.cliniflow.contrats.NotificationEnvoyee;
import com.cliniflow.contrats.Sujets;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Reçoit les comptes rendus du service de notifications et les ajoute au journal des avis. */
@Component
@ConditionalOnProperty(prefix = "cliniflow.kafka", name = "enabled", havingValue = "true")
public class AvisKafkaListener {

    private final AvisService service;

    public AvisKafkaListener(AvisService service) {
        this.service = service;
    }

    @KafkaListener(topics = Sujets.NOTIFICATIONS_ENVOYEES, containerFactory = "fabriqueEcouteurAvis")
    public void recevoir(NotificationEnvoyee notification) {
        service.enregistrer(notification);
    }
}
