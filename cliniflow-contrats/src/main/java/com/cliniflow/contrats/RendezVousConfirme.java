package com.cliniflow.contrats;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Événement « rendez-vous confirmé », version 1 du contrat.
 * Il porte tout ce dont le service de notifications a besoin, pour qu'il n'ait jamais à rappeler l'API
 * (couplage faible, et le service continue de fonctionner si l'API est momentanément indisponible).
 *
 * @param evenementId identifiant unique, utilisé par le consommateur pour l'idempotence
 * @param langue      FR ou EN, langue de communication préférée du patient
 * @param debut       heure locale de la clinique (America/Toronto)
 */
public record RendezVousConfirme(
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

    public boolean enAnglais() {
        return "EN".equalsIgnoreCase(langue);
    }
}
