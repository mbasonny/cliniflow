package com.cliniflow.rapports;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.cliniflow.rapports.stockage.StockageObjets;
import com.cliniflow.rapports.stockage.StockageS3;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;

/**
 * Lambda GenererRapport : relit l'export validé, calcule les statistiques et écrit
 * rapports/AAAA-MM-JJ.json et rapports/AAAA-MM-JJ.csv dans le même bucket.
 * Handler AWS : com.cliniflow.rapports.GenererRapportHandler::handleRequest
 */
public class GenererRapportHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    static final String PREFIXE_RAPPORTS = "rapports/";
    /** Marque d'ordre d'octets : Excel affiche alors correctement les accents des noms. */
    private static final byte[] BOM_UTF8 = {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final ObjectMapper JSON = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);

    private final StockageObjets stockage;
    private final Clock horloge;

    public GenererRapportHandler() {
        this(new StockageS3(), Clock.systemUTC());
    }

    public GenererRapportHandler(StockageObjets stockage, Clock horloge) {
        this.stockage = stockage;
        this.horloge = horloge;
    }

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> evenement, Context contexte) {
        String bucket = String.valueOf(evenement.get("bucket"));
        String cle = String.valueOf(evenement.get("cle"));
        String date = ValidateurExport.extraireDate(cle).toString();

        byte[] contenu = stockage.lire(bucket, cle)
                .orElseThrow(() -> new ExportInvalideException("L'objet s3://" + bucket + "/" + cle + " a disparu."));
        RapportQuotidien rapport = CalculsRapport.construire(lire(contenu), date,
                Instant.now(horloge).truncatedTo(ChronoUnit.SECONDS).toString());

        String cleJson = PREFIXE_RAPPORTS + date + ".json";
        String cleCsv = PREFIXE_RAPPORTS + date + ".csv";
        stockage.ecrire(bucket, cleJson, ecrire(rapport), "application/json; charset=utf-8");
        stockage.ecrire(bucket, cleCsv, avecBom(CalculsRapport.enCsv(rapport)), "text/csv; charset=utf-8");

        Journal.info(contexte, "Rapport généré",
                Map.of("cleJson", cleJson, "cleCsv", cleCsv, "tauxAnnulation", rapport.tauxAnnulation()));
        return Map.of("bucket", bucket, "cleJson", cleJson, "cleCsv", cleCsv, "nombre", rapport.nombreRendezVous());
    }

    private static JsonNode lire(byte[] contenu) {
        try {
            return JSON.readTree(contenu);
        } catch (IOException e) {
            throw new ExportInvalideException("Export illisible.", e);
        }
    }

    private static byte[] ecrire(RapportQuotidien rapport) {
        try {
            return JSON.writeValueAsBytes(rapport);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static byte[] avecBom(String csv) {
        byte[] corps = csv.getBytes(StandardCharsets.UTF_8);
        byte[] resultat = new byte[BOM_UTF8.length + corps.length];
        System.arraycopy(BOM_UTF8, 0, resultat, 0, BOM_UTF8.length);
        System.arraycopy(corps, 0, resultat, BOM_UTF8.length, corps.length);
        return resultat;
    }
}
