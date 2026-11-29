package com.cliniflow.rapports;

import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.StreamSupport;

/**
 * Calculs du rapport quotidien. Module pur : il ne dépend ni d'AWS ni de Lambda,
 * ce qui permet de le tester en quelques millisecondes et de le réutiliser dans l'API.
 */
public final class CalculsRapport {

    static final List<String> STATUTS = List.of("PLANIFIE", "CONFIRME", "ANNULE", "COMPLETE");
    static final String SANS_TRIAGE = "nonEvalue";

    private CalculsRapport() {
    }

    public static RapportQuotidien construire(JsonNode rendezVous, String date, String genereLe) {
        List<JsonNode> liste = StreamSupport.stream(rendezVous.spliterator(), false).toList();
        return new RapportQuotidien(date, genereLe, liste.size(), parStatut(liste), parProfessionnel(liste),
                tauxAnnulation(liste), repartitionTriage(liste));
    }

    /** Chaque statut connu apparaît, même à zéro, pour que le rapport garde toujours la même forme. */
    static Map<String, Integer> parStatut(List<JsonNode> liste) {
        Map<String, Integer> resultat = new LinkedHashMap<>();
        STATUTS.forEach(s -> resultat.put(s, 0));
        liste.forEach(rv -> resultat.merge(rv.path("statut").asText("INCONNU"), 1, Integer::sum));
        return resultat;
    }

    /** Trié par nom de professionnel : deux exécutions sur les mêmes données donnent le même fichier. */
    static Map<String, Integer> parProfessionnel(List<JsonNode> liste) {
        Map<String, Integer> resultat = new TreeMap<>();
        liste.forEach(rv -> resultat.merge(rv.path("professionnel").asText("Inconnu"), 1, Integer::sum));
        return resultat;
    }

    static double tauxAnnulation(List<JsonNode> liste) {
        if (liste.isEmpty()) {
            return 0.0;
        }
        long annules = liste.stream().filter(rv -> "ANNULE".equals(rv.path("statut").asText())).count();
        return BigDecimal.valueOf(annules).divide(BigDecimal.valueOf(liste.size()), 4, RoundingMode.HALF_UP)
                .doubleValue();
    }

    static Map<String, Integer> repartitionTriage(List<JsonNode> liste) {
        Map<String, Integer> resultat = new LinkedHashMap<>();
        for (int n = 1; n <= 5; n++) {
            resultat.put(String.valueOf(n), 0);
        }
        resultat.put(SANS_TRIAGE, 0);
        for (JsonNode rv : liste) {
            JsonNode niveau = rv.get("niveauTriage");
            String cle = niveau == null || niveau.isNull() ? SANS_TRIAGE : niveau.asText();
            resultat.merge(resultat.containsKey(cle) ? cle : SANS_TRIAGE, 1, Integer::sum);
        }
        return resultat;
    }

    /** Format long à trois colonnes (categorie, cle, valeur) : lisible dans un tableur et facile à recharger. */
    public static String enCsv(RapportQuotidien r) {
        StringBuilder csv = new StringBuilder("categorie,cle,valeur\n");
        ligne(csv, "resume", "date", r.date());
        ligne(csv, "resume", "nombreRendezVous", r.nombreRendezVous());
        ligne(csv, "resume", "tauxAnnulation", r.tauxAnnulation());
        r.parStatut().forEach((k, v) -> ligne(csv, "statut", k, v));
        r.parProfessionnel().forEach((k, v) -> ligne(csv, "professionnel", k, v));
        r.repartitionTriage().forEach((k, v) -> ligne(csv, "triage", k, v));
        return csv.toString();
    }

    private static void ligne(StringBuilder csv, String categorie, String cle, Object valeur) {
        csv.append(categorie).append(',').append(echapper(cle)).append(',').append(valeur).append('\n');
    }

    /** RFC 4180 : une valeur qui contient une virgule ou un guillemet est entourée de guillemets. */
    static String echapper(String valeur) {
        if (valeur.contains(",") || valeur.contains("\"")) {
            return "\"" + valeur.replace("\"", "\"\"") + "\"";
        }
        return valeur;
    }
}
