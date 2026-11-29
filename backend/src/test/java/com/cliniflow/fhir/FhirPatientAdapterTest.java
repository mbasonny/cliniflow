package com.cliniflow.fhir;

import static org.assertj.core.api.Assertions.assertThat;

import com.cliniflow.patient.Langue;
import com.cliniflow.patient.Patient;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FhirPatientAdapterTest {

    private final FhirPatientAdapter adaptateur = new FhirPatientAdapter();

    @Test
    void produitUneRessourcePatientConformeAuFormatFhir() throws Exception {
        Patient emily = new Patient("Roy", "Emily", LocalDate.of(2016, 1, 25), "ROYE16512511",
                null, "819-555-0177", Langue.EN);
        ReflectionTestUtils.setField(emily, "id", 3L);

        String json = new ObjectMapper().writeValueAsString(adaptateur.adapter(emily));

        assertThat(json)
                .contains("\"resourceType\":\"Patient\"")
                .contains("\"id\":\"3\"")
                .contains("\"family\":\"Roy\"")
                .contains("\"birthDate\":\"2016-01-25\"")
                .contains("\"code\":\"en-CA\"")
                .contains("\"system\":\"phone\"")
                // Pas de courriel : la liste ne contient pas d'entrée email vide
                .doesNotContain("email");
    }
}
