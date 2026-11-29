package com.cliniflow.rendezvous;

import com.cliniflow.contrats.RendezVousConfirme;
import com.cliniflow.contrats.Sujets;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Abonné à l'événement de domaine, actif quand cliniflow.kafka.enabled=true.
 * AFTER_COMMIT garantit qu'on n'annonce pas un rendez-vous confirmé si la transaction a finalement échoué.
 *
 * Limite connue : si Kafka est indisponible juste après le commit, le message est perdu.
 * La solution robuste est le patron « boîte d'envoi transactionnelle » (outbox).
 * Voir docs/adr/0002-evenements-kafka.md.
 */
@Component
@ConditionalOnProperty(prefix = "cliniflow.kafka", name = "enabled", havingValue = "true")
public class RendezVousKafkaPublisher {

    private static final Logger log = LoggerFactory.getLogger(RendezVousKafkaPublisher.class);

    private final KafkaTemplate<String, Object> kafka;

    public RendezVousKafkaPublisher(KafkaTemplate<String, Object> kafka) {
        this.kafka = kafka;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publier(RendezVousConfirme evenement) {
        // La clé est l'identifiant du rendez-vous : tous ses messages vont dans la même partition, donc dans l'ordre.
        kafka.send(Sujets.RENDEZVOUS_CONFIRMES, String.valueOf(evenement.rendezVousId()), evenement)
                .whenComplete((resultat, erreur) -> {
                    if (erreur != null) {
                        log.error("Échec de publication de l'événement {}", evenement.evenementId(), erreur);
                    } else {
                        log.info("Événement {} publié sur {} (partition {})", evenement.evenementId(),
                                Sujets.RENDEZVOUS_CONFIRMES, resultat.getRecordMetadata().partition());
                    }
                });
    }
}
