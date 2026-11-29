package com.cliniflow.rapports;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.cliniflow.rapports.stockage.StockageObjets;
import com.cliniflow.rapports.stockage.StockageS3;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.util.Map;

/**
 * Lambda ValiderExport : première étape de la machine à états du rapport quotidien.
 * Entrée {bucket, cle} ; sortie {bucket, cle, date, nombre}.
 * Handler AWS : com.cliniflow.rapports.ValiderExportHandler::handleRequest
 */
public class ValiderExportHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    private static final ObjectMapper JSON = new ObjectMapper();

    private final StockageObjets stockage;
    private final String bucketParDefaut;

    /**
     * Constructeur appelé par le runtime Lambda. Le client S3 est créé une seule fois, pendant le démarrage
     * à froid, puis réutilisé par toutes les invocations « à chaud » du même environnement d'exécution.
     */
    public ValiderExportHandler() {
        this(new StockageS3(), System.getenv().getOrDefault("BUCKET_NAME", ""));
    }

    public ValiderExportHandler(StockageObjets stockage, String bucketParDefaut) {
        this.stockage = stockage;
        this.bucketParDefaut = bucketParDefaut;
    }

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> evenement, Context contexte) {
        String bucket = texte(evenement.get("bucket"), bucketParDefaut);
        String cle = texte(evenement.get("cle"), "");
        if (bucket.isBlank()) {
            throw new ExportInvalideException("Aucun bucket fourni dans l'événement ni dans BUCKET_NAME.");
        }
        String date = ValidateurExport.extraireDate(cle).toString();

        byte[] contenu = stockage.lire(bucket, cle)
                .orElseThrow(() -> new ExportInvalideException("L'objet s3://" + bucket + "/" + cle + " est introuvable."));
        int nombre = ValidateurExport.valider(lireJson(contenu, bucket, cle));

        Journal.info(contexte, "Export valide", Map.of("bucket", bucket, "cle", cle, "nombre", nombre));
        return Map.of("bucket", bucket, "cle", cle, "date", date, "nombre", nombre);
    }

    private static JsonNode lireJson(byte[] contenu, String bucket, String cle) {
        try {
            return JSON.readTree(contenu);
        } catch (IOException e) {
            throw new ExportInvalideException("L'objet s3://" + bucket + "/" + cle + " n'est pas un JSON valide.", e);
        }
    }

    private static String texte(Object valeur, String parDefaut) {
        return valeur == null || String.valueOf(valeur).isBlank() ? parDefaut : String.valueOf(valeur);
    }
}
