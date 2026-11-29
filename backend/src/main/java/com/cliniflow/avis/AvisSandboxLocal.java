package com.cliniflow.avis;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.ComposeurMessage;
import com.cliniflow.contrats.Masquage;
import com.cliniflow.contrats.NotificationEnvoyee;
import com.cliniflow.contrats.RendezVousConfirme;
import com.cliniflow.contrats.StatutEnvoi;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Adaptateur BAC À SABLE, actif quand Kafka est désactivé (développement, démonstration hors ligne).
 * Il joue le rôle du service de notifications dans le même processus : compose l'avis bilingue,
 * « l'envoie » sans rien transmettre et l'inscrit au journal. Aucun courriel ni SMS réel ne part.
 */
@Component
@ConditionalOnProperty(prefix = "cliniflow.kafka", name = "enabled", havingValue = "false", matchIfMissing = true)
public class AvisSandboxLocal {

    static final String FOURNISSEUR = "sandbox-local";
    private static final Logger log = LoggerFactory.getLogger(AvisSandboxLocal.class);

    private final AvisService service;
    private final Clock horloge;

    public AvisSandboxLocal(AvisService service, Clock horloge) {
        this.service = service;
        this.horloge = horloge;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void surConfirmation(RendezVousConfirme evenement) {
        var message = ComposeurMessage.composer(evenement);
        if (evenement.courriel() != null && !evenement.courriel().isBlank()) {
            enregistrer(evenement, Canal.COURRIEL, Masquage.courriel(evenement.courriel()), message.sujet(), message.corps());
        }
        if (evenement.telephone() != null && !evenement.telephone().isBlank()) {
            enregistrer(evenement, Canal.SMS, Masquage.telephone(evenement.telephone()), message.sujet(), message.corps());
        }
    }

    private void enregistrer(RendezVousConfirme e, Canal canal, String destinataire, String sujet, String corps) {
        String identifiant = "sandbox-" + canal.name().toLowerCase() + "-" + UUID.randomUUID();
        service.enregistrer(new NotificationEnvoyee(e.evenementId(), e.rendezVousId(), e.patientId(), canal,
                destinataire, sujet, corps, StatutEnvoi.ENVOYE, FOURNISSEUR, identifiant, null, Instant.now(horloge)));
        log.info("[SANDBOX] {} simulé vers {} pour le rendez-vous {}", canal, destinataire, e.rendezVousId());
    }
}
