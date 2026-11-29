package com.cliniflow.rendezvous.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * La validation de forme (champs requis, bornes) se fait ici avec Bean Validation.
 * La validation métier (horaires, chevauchement) se fait dans la chaîne de règles.
 *
 * @param appelId consultation téléphonique d'origine (facultatif) : son niveau de triage est repris
 */
public record RendezVousRequest(
        @NotNull Long patientId,
        @NotNull LocalDateTime debut,
        @NotNull @Min(10) @Max(120) Integer dureeMinutes,
        @NotBlank @Size(max = 255) String motif,
        @NotBlank @Size(max = 100) String professionnel,
        Long appelId) {

    public RendezVousRequest(Long patientId, LocalDateTime debut, Integer dureeMinutes, String motif, String professionnel) {
        this(patientId, debut, dureeMinutes, motif, professionnel, null);
    }
}
