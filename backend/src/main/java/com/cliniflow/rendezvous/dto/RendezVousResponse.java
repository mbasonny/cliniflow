package com.cliniflow.rendezvous.dto;

import com.cliniflow.rendezvous.RendezVous;
import com.cliniflow.rendezvous.StatutRendezVous;
import java.time.LocalDateTime;

public record RendezVousResponse(
        Long id,
        Long patientId,
        String patientNomComplet,
        LocalDateTime debut,
        LocalDateTime fin,
        String motif,
        String professionnel,
        StatutRendezVous statut) {

    public static RendezVousResponse depuis(RendezVous r) {
        return new RendezVousResponse(r.getId(), r.getPatient().getId(), r.getPatient().nomComplet(),
                r.getDebut(), r.getFin(), r.getMotif(), r.getProfessionnel(), r.getStatut());
    }
}
