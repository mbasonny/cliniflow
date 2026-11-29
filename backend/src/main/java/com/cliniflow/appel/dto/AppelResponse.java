package com.cliniflow.appel.dto;

import com.cliniflow.appel.Appel;
import com.cliniflow.triage.NiveauPriorite;
import com.cliniflow.triage.Orientation;
import java.time.Instant;

public record AppelResponse(
        Long id,
        Instant recuLe,
        Long patientId,
        String nomAppelant,
        String motif,
        int niveau,
        String libelle,
        Orientation orientation,
        String infirmiere,
        String notes) {

    public static AppelResponse depuis(Appel a) {
        Long patientId = a.getPatient() == null ? null : a.getPatient().getId();
        return new AppelResponse(a.getId(), a.getRecuLe(), patientId, a.getNomAppelant(), a.getMotif(),
                a.getNiveau(), NiveauPriorite.deNiveau(a.getNiveau()).libelle(), a.getOrientation(),
                a.getInfirmiere(), a.getNotes());
    }
}
