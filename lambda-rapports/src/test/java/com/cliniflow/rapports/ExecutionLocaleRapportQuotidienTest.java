package com.cliniflow.rapports;

import static org.assertj.core.api.Assertions.assertThat;

import com.cliniflow.rapports.local.ExecutionLocaleRapportQuotidien;
import com.cliniflow.rapports.local.ExecutionLocaleRapportQuotidien.Etape;
import com.cliniflow.rapports.local.ExecutionLocaleRapportQuotidien.Statut;
import com.cliniflow.rapports.stockage.StockageMemoire;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ExecutionLocaleRapportQuotidienTest {

    private static final String BUCKET = "cliniflow-rapports-test";
    private final StockageMemoire stockage = new StockageMemoire();
    private final ExecutionLocaleRapportQuotidien execution = new ExecutionLocaleRapportQuotidien(stockage,
            Clock.fixed(Instant.parse("2026-11-04T06:00:00Z"), ZoneOffset.UTC));

    @Test
    void lExportDeDemonstrationProduitLesRapportsJsonEtCsv() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/exports/2026-11-03.json")) {
            stockage.ecrire(BUCKET, "exports/2026-11-03.json", in.readAllBytes(), "application/json");
        }

        var resultat = execution.executer(BUCKET, "exports/2026-11-03.json");

        assertThat(resultat.statut()).isEqualTo(Statut.SUCCES);
        assertThat(resultat.etapes()).extracting(Etape::nom)
                .containsExactly("EntreeFournie", "ValiderExport", "VerifierNombre", "GenererRapport");
        String json = new String(stockage.lire(BUCKET, "rapports/2026-11-03.json").orElseThrow(), StandardCharsets.UTF_8);
        assertThat(json).contains("\"genereLe\" : \"2026-11-04T06:00:00Z\"");
        byte[] csv = stockage.lire(BUCKET, "rapports/2026-11-03.csv").orElseThrow();
        assertThat(csv[0]).isEqualTo((byte) 0xEF);
    }

    @Test
    void unExportVideSeTermineSansRapport() {
        stockage.ecrire(BUCKET, "exports/2026-11-05.json", "[]".getBytes(StandardCharsets.UTF_8), "application/json");

        var resultat = execution.executer(BUCKET, "exports/2026-11-05.json");

        assertThat(resultat.statut()).isEqualTo(Statut.AUCUN_RENDEZ_VOUS);
        assertThat(stockage.lire(BUCKET, "rapports/2026-11-05.json")).isEmpty();
    }

    @Test
    void unExportAbsentAboutitALEtatEchecValidation() {
        var resultat = execution.executer(BUCKET, "exports/2026-11-06.json");

        assertThat(resultat.statut()).isEqualTo(Statut.ECHEC);
        assertThat(resultat.etapes()).last().extracting(Etape::nom).isEqualTo("EchecValidation");
        assertThat(resultat.erreur()).contains("introuvable");
    }

    @Test
    void unJsonIllisibleEstUnExportInvalide() {
        stockage.ecrire(BUCKET, "exports/2026-11-07.json", "{pas du json".getBytes(StandardCharsets.UTF_8), "application/json");

        assertThat(execution.executer(BUCKET, "exports/2026-11-07.json").erreur()).contains("JSON valide");
    }
}
