package com.cliniflow.rapports;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ValidateurExportTest {

    private final ObjectMapper json = new ObjectMapper();

    private static final String RDV = """
            {"id":1,"patientId":1,"patientNomComplet":"Julie Tremblay","debut":"2026-11-03T09:00:00",
             "fin":"2026-11-03T09:30:00","motif":"Suivi","professionnel":"Dre Martin","statut":"%s"%s}
            """;

    @Test
    void extraitLaDateDeLaCle() {
        assertThat(ValidateurExport.extraireDate("exports/2026-11-03.json")).isEqualTo(LocalDate.of(2026, 11, 3));
    }

    @ParameterizedTest
    @ValueSource(strings = {"exports/2026-02-30.json", "rapports/2026-11-03.json", "exports/03-11-2026.json", ""})
    void refuseUneCleInvalide(String cle) {
        assertThatThrownBy(() -> ValidateurExport.extraireDate(cle)).isInstanceOf(ExportInvalideException.class);
    }

    @Test
    void compteLesRendezVousDUnExportConforme() throws Exception {
        var donnees = json.readTree("[" + RDV.formatted("CONFIRME", "") + "," + RDV.formatted("ANNULE", ",\"niveauTriage\":3") + "]");
        assertThat(ValidateurExport.valider(donnees)).isEqualTo(2);
    }

    @Test
    void refuseUnStatutInconnu() throws Exception {
        var donnees = json.readTree("[" + RDV.formatted("PERDU", "") + "]");
        assertThatThrownBy(() -> ValidateurExport.valider(donnees)).hasMessageContaining("statut inconnu : PERDU");
    }

    @Test
    void refuseUnNiveauDeTriageHorsBornes() throws Exception {
        var donnees = json.readTree("[" + RDV.formatted("CONFIRME", ",\"niveauTriage\":7") + "]");
        assertThatThrownBy(() -> ValidateurExport.valider(donnees)).hasMessageContaining("niveau de triage invalide");
    }

    @Test
    void refuseUnChampManquantEtUnContenuQuiNestPasUneListe() throws Exception {
        assertThatThrownBy(() -> ValidateurExport.valider(json.readTree("[{\"id\":1}]")))
                .hasMessageContaining("patientId");
        assertThatThrownBy(() -> ValidateurExport.valider(json.readTree("{}")))
                .hasMessageContaining("liste JSON");
    }
}
