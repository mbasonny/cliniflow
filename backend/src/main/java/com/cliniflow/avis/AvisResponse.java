package com.cliniflow.avis;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.StatutEnvoi;
import java.time.Instant;

public record AvisResponse(Long id, Long rendezVousId, Long patientId, Canal canal, String destinataireMasque,
                           String sujet, String corps, StatutEnvoi statut, String fournisseur,
                           String identifiantFournisseur, String erreur, Instant traiteLe) {

    static AvisResponse depuis(AvisPatient a) {
        return new AvisResponse(a.getId(), a.getRendezVousId(), a.getPatientId(), a.getCanal(),
                a.getDestinataireMasque(), a.getSujet(), a.getCorps(), a.getStatut(), a.getFournisseur(),
                a.getIdentifiantFournisseur(), a.getErreur(), a.getTraiteLe());
    }
}
