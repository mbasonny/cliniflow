package com.cliniflow.contrats;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ComposeurMessageTest {

    private static RendezVousConfirme evenement(String langue) {
        return new RendezVousConfirme(UUID.randomUUID(), 10L, 1L, "Julie", "julie@example.com", "514-555-0101",
                langue, LocalDateTime.of(2026, 12, 3, 9, 30), "Dre Martin", Instant.now());
    }

    @Test
    void composeEnFrancaisParDefaut() {
        MessageCompose message = ComposeurMessage.composer(evenement("FR"));

        assertThat(message.sujet()).isEqualTo("CliniFlow : rendez-vous confirmé");
        assertThat(message.corps())
                .startsWith("Bonjour Julie, votre rendez-vous avec Dre Martin")
                .contains("jeudi 3 décembre 2026 à 09 h 30");
    }

    @Test
    void composeEnAnglaisPourUnPatientAnglophone() {
        MessageCompose message = ComposeurMessage.composer(evenement("EN"));

        assertThat(message.sujet()).isEqualTo("CliniFlow: appointment confirmed");
        assertThat(message.corps()).contains("Thursday, December 3, 2026 at 9:30");
    }

    @Test
    void leCorpsTientDansUnSms() {
        assertThat(ComposeurMessage.composer(evenement("FR")).corps()).hasSizeLessThan(300);
    }
}
