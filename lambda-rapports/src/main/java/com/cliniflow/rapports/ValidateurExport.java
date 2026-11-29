package com.cliniflow.rapports;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Règles de validation de l'export quotidien. Classe pure, sans AWS : elle se teste directement.
 */
public final class ValidateurExport {

    static final List<String> CHAMPS_REQUIS =
            List.of("id", "patientId", "patientNomComplet", "debut", "fin", "motif", "professionnel", "statut");
    static final Set<String> STATUTS_VALIDES = Set.of("PLANIFIE", "CONFIRME", "ANNULE", "COMPLETE");
    private static final Pattern MOTIF_CLE = Pattern.compile("^exports/(\\d{4}-\\d{2}-\\d{2})\\.json$");

    private ValidateurExport() {
    }

    /** Retourne la date AAAA-MM-JJ contenue dans la clé, ou lève ExportInvalideException. */
    public static LocalDate extraireDate(String cle) {
        Matcher m = MOTIF_CLE.matcher(cle == null ? "" : cle);
        if (!m.matches()) {
            throw new ExportInvalideException("La clé « " + cle + " » ne suit pas le format exports/AAAA-MM-JJ.json.");
        }
        try {
            return LocalDate.parse(m.group(1));
        } catch (DateTimeParseException e) {
            throw new ExportInvalideException("La date « " + m.group(1) + " » de la clé n'existe pas.", e);
        }
    }

    /** Vérifie la structure de l'export et retourne le nombre de rendez-vous. */
    public static int valider(JsonNode donnees) {
        if (donnees == null || !donnees.isArray()) {
            throw new ExportInvalideException("Le contenu de l'export doit être une liste JSON.");
        }
        for (int position = 0; position < donnees.size(); position++) {
            JsonNode element = donnees.get(position);
            if (!element.isObject()) {
                throw new ExportInvalideException("L'élément " + position + " n'est pas un objet JSON.");
            }
            List<String> manquants = CHAMPS_REQUIS.stream().filter(c -> !element.has(c)).toList();
            if (!manquants.isEmpty()) {
                throw new ExportInvalideException("L'élément " + position + " ne contient pas les champs requis : "
                        + String.join(", ", manquants) + ".");
            }
            String statut = element.get("statut").asText();
            if (!STATUTS_VALIDES.contains(statut)) {
                throw new ExportInvalideException("L'élément " + position + " a un statut inconnu : " + statut + ".");
            }
            JsonNode niveau = element.get("niveauTriage");
            if (niveau != null && !niveau.isNull()
                    && (!niveau.isInt() || niveau.asInt() < 1 || niveau.asInt() > 5)) {
                throw new ExportInvalideException(
                        "L'élément " + position + " a un niveau de triage invalide : " + niveau + ".");
            }
        }
        return donnees.size();
    }
}
