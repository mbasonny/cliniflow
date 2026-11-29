package com.cliniflow.patient.dto;

import com.cliniflow.patient.Langue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

/**
 * Données reçues pour créer un patient.
 * Le numéro d'assurance maladie suit le format québécois : 4 lettres puis 8 chiffres.
 */
public record PatientRequest(
        @NotBlank @Size(max = 100) String nom,
        @NotBlank @Size(max = 100) String prenom,
        @NotNull @Past LocalDate dateNaissance,
        @NotBlank @Pattern(regexp = "^[A-Z]{4}\\d{8}$", message = "format attendu : 4 lettres majuscules puis 8 chiffres")
        String numeroAssuranceMaladie,
        @Email String courriel,
        @Size(max = 20) String telephone,
        Langue languePreferee) {
}
