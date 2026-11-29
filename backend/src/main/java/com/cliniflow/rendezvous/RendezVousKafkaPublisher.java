package com.cliniflow.rendezvous;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Abonné à l'événement de domaine. AFTER_COMMIT garantit qu'on n'annonce pas
 * un rendez-vous confirmé si la transaction a finalement échoué.
 *
 * Limite connue : si Kafka est indisponible juste après le commit, le message est perdu.
 * La solution robuste est le patron « boîte d'envoi transactionnelle » (outbox) :
 * écrire l'événement dans une table pendant la transaction, puis le relayer vers Kafka.
 * Voir docs/adr/0002-evenements-kafka.md.
 */
@Component
public class RendezVousKafkaPublisher {

    private static final Logger log = LoggerFactory.getLogger(RendezVousKafkaPublisher.class);

    private final KafkaTemplate<String, Object> kafka;
    private final String sujet;

    public RendezVousKafkaPublisher(KafkaTemplate<String, Object> kafka,
                                    @Value("${cliniflow.kafka.sujet-rendezvous-confirmes}") String sujet) {
        this.kafka = kafka;
        this.sujet = sujet;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publier(RendezVousConfirmeEvent evenement) {
        // La clé est l'identifiant du rendez-vous : tous ses messages vont dans la même
        // partition et restent donc dans l'ordre.
        kafka.send(sujet, String.valueOf(evenement.rendezVousId()), evenement)
                .whenComplete((resultat, erreur) -> {
                    if (erreur != null) {
                        log.error("Échec de publication de l'événement {}", evenement.evenementId(), erreur);
                    } else {
                        log.info("Événement {} publié sur {} (partition {})", evenement.evenementId(), sujet,
                                resultat.getRecordMetadata().partition());
                    }
                });
    }
}
