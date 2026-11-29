package com.cliniflow.rendezvous;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Événement de domaine publié quand un rendez-vous est confirmé.
 * C'est aussi le format du message Kafka : il porte tout ce dont le service
 * de notifications a besoin, pour qu'il n'ait pas à rappeler l'API.
 */
public record RendezVousConfirmeEvent(
        UUID evenementId,
        Long rendezVousId,
        Long patientId,
        String patientPrenom,
        String courriel,
        String telephone,
        String langue,
        LocalDateTime debut,
        String professionnel,
        Instant survenuLe) {

    public static RendezVousConfirmeEvent depuis(RendezVous r) {
        var p = r.getPatient();
        return new RendezVousConfirmeEvent(UUID.randomUUID(), r.getId(), p.getId(), p.getPrenom(),
                p.getCourriel(), p.getTelephone(), p.getLanguePreferee().name(),
                r.getDebut(), r.getProfessionnel(), Instant.now());
    }
}
