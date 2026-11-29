package com.cliniflow.patient.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class PatientResponseTest {

    @Test
    void masqueLeNumeroDAssuranceMaladie() {
        assertThat(PatientResponse.masquer("TREJ85541218")).isEqualTo("TREJ ****1218");
    }

    @Test
    void neRevelePasUnNumeroMalForme() {
        assertThat(PatientResponse.masquer("ABC")).isEqualTo("****");
        assertThat(PatientResponse.masquer(null)).isEqualTo("****");
    }
}
