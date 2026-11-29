package com.cliniflow.contrats;

import java.time.Instant;
import java.util.UUID;

/**
 * Compte rendu d'un envoi, publié par le service de notifications et conservé par l'API
 * dans le journal des avis. Le destinataire est déjà masqué : aucune donnée de contact
 * complète ne transite dans ce sujet.
 */
public record NotificationEnvoyee(
        UUID evenementId,
        Long rendezVousId,
        Long patientId,
        Canal canal,
        String destinataireMasque,
        String sujet,
        String corps,
        StatutEnvoi statut,
        String fournisseur,
        String identifiantFournisseur,
        String erreur,
        Instant traiteeLe) {
}
