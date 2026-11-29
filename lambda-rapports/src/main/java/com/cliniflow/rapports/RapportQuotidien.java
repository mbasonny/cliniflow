package com.cliniflow.rapports;

import java.util.Map;

/**
 * Rapport quotidien des rendez-vous, sérialisé en JSON dans rapports/AAAA-MM-JJ.json.
 *
 * @param tauxAnnulation proportion de rendez-vous annulés, entre 0 et 1
 * @param repartitionTriage nombre de rendez-vous par niveau de triage (1 à 5) et « nonEvalue »
 */
public record RapportQuotidien(
        String date,
        String genereLe,
        int nombreRendezVous,
        Map<String, Integer> parStatut,
        Map<String, Integer> parProfessionnel,
        double tauxAnnulation,
        Map<String, Integer> repartitionTriage) {
}
