package com.cliniflow.rapports;

import com.amazonaws.services.lambda.runtime.Context;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Journalisation JSON structurée : une ligne par message, interrogeable dans CloudWatch Logs Insights.
 * Hors Lambda (tests, simulation locale), le contexte est nul et rien n'est écrit.
 */
final class Journal {

    private static final ObjectMapper JSON = new ObjectMapper();

    private Journal() {
    }

    static void info(Context contexte, String message, Map<String, Object> champs) {
        if (contexte == null) {
            return;
        }
        Map<String, Object> ligne = new LinkedHashMap<>();
        ligne.put("niveau", "INFO");
        ligne.put("message", message);
        ligne.put("requestId", contexte.getAwsRequestId());
        ligne.putAll(champs);
        try {
            contexte.getLogger().log(JSON.writeValueAsString(ligne) + "\n");
        } catch (JsonProcessingException e) {
            contexte.getLogger().log(message + "\n");
        }
    }
}
