package com.cliniflow.rendezvous.validation;

import java.time.LocalDateTime;

/** Données qu'examine chaque maillon de la chaîne de validation. */
public record DemandeRendezVous(Long patientId, LocalDateTime debut, LocalDateTime fin, String professionnel) {
}
