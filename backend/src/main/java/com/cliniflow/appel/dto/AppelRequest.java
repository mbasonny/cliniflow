package com.cliniflow.appel.dto;

import com.cliniflow.triage.dto.EvaluationTriageRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** @Valid sur evaluation : les contraintes de l'objet imbriqué sont vérifiées elles aussi. */
public record AppelRequest(
        Long patientId,
        @NotBlank @Size(max = 150) String nomAppelant,
        @NotBlank @Size(max = 20) String telephoneAppelant,
        @NotBlank @Size(max = 255) String motif,
        @Size(max = 2000) String notes,
        @NotNull @Valid EvaluationTriageRequest evaluation) {
}
