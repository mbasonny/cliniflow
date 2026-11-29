package com.cliniflow.rapports;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CalculsRapportTest {

    private JsonNode export;

    @BeforeEach
    void charger() throws Exception {
        try (InputStream in = getClass().getResourceAsStream("/exports/2026-11-03.json")) {
            export = new ObjectMapper().readTree(in);
        }
    }

    @Test
    void calculeLesTotauxDeLExportDeDemonstration() {
        RapportQuotidien r = CalculsRapport.construire(export, "2026-11-03", "2026-11-04T06:00:00Z");

        assertThat(r.nombreRendezVous()).isEqualTo(export.size());
        assertThat(r.parStatut()).containsOnlyKeys("PLANIFIE", "CONFIRME", "ANNULE", "COMPLETE");
        assertThat(r.parStatut().values().stream().mapToInt(Integer::intValue).sum()).isEqualTo(export.size());
        assertThat(List.copyOf(r.parProfessionnel().keySet())).isSorted();
        assertThat(r.repartitionTriage()).containsKeys("1", "2", "3", "4", "5", "nonEvalue");
        assertThat(r.tauxAnnulation()).isBetween(0.0, 1.0);
    }

    @Test
    void unExportVideDonneUnTauxNul() throws Exception {
        RapportQuotidien r = CalculsRapport.construire(new ObjectMapper().readTree("[]"), "2026-11-03", "x");
        assertThat(r.tauxAnnulation()).isZero();
        assertThat(r.parStatut()).containsEntry("CONFIRME", 0);
    }

    @Test
    void leCsvEstAuFormatLongEtEchappeLesVirgules() {
        RapportQuotidien r = CalculsRapport.construire(export, "2026-11-03", "x");
        String csv = CalculsRapport.enCsv(r);

        assertThat(csv).startsWith("categorie,cle,valeur\nresume,date,2026-11-03\n");
        assertThat(csv).contains("statut,CONFIRME,");
        assertThat(CalculsRapport.echapper("Martin, Dre")).isEqualTo("\"Martin, Dre\"");
    }
}
