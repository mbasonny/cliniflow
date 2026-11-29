package com.cliniflow.contrats;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MasquageTest {

    @ParameterizedTest
    @CsvSource({
            "julie.tremblay@example.com, j***@example.com",
            "a@b.ca, a***@b.ca",
            "sans-arobase, ***"
    })
    void masqueLesCourriels(String brut, String attendu) {
        assertThat(Masquage.courriel(brut)).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource({
            "514-555-0101, ***-***-0101",
            "+1 (418) 555-0144, ***-***-0144",
            "12, ***"
    })
    void masqueLesTelephones(String brut, String attendu) {
        assertThat(Masquage.telephone(brut)).isEqualTo(attendu);
    }

    @ParameterizedTest
    @CsvSource(value = {"''", "'   '"})
    void uneValeurAbsenteResteAbsente(String vide) {
        assertThat(Masquage.courriel(vide)).isNull();
        assertThat(Masquage.telephone(vide)).isNull();
    }
}
