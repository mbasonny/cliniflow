package com.cliniflow.rendezvous;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StatutRendezVousTest {

    @ParameterizedTest(name = "{0} vers {1} : {2}")
    @CsvSource({
            "PLANIFIE, CONFIRME, true",
            "PLANIFIE, ANNULE, true",
            "PLANIFIE, COMPLETE, false",
            "CONFIRME, COMPLETE, true",
            "CONFIRME, PLANIFIE, false",
            "ANNULE, CONFIRME, false",
            "COMPLETE, ANNULE, false"
    })
    void transitions(StatutRendezVous depart, StatutRendezVous cible, boolean permise) {
        assertThat(depart.peutPasserA(cible)).isEqualTo(permise);
    }
}
