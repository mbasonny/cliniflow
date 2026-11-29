package com.cliniflow.rendezvous.validation;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cliniflow.commun.RegleMetierException;
import com.cliniflow.rendezvous.RendezVousRepository;
import com.cliniflow.rendezvous.StatutRendezVous;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ChaineValidationTest {

    /** Horloge figée au lundi 2 novembre 2026, 10 h, heure de Montréal. */
    private static final Clock HORLOGE = Clock.fixed(Instant.parse("2026-11-02T15:00:00Z"), ZoneId.of("America/Toronto"));

    @Mock
    private RendezVousRepository repository;

    private RegleRendezVous chaine;

    @BeforeEach
    void assembler() {
        chaine = new ChaineValidationConfig().chaineValidationRendezVous(
                HORLOGE, repository, LocalTime.of(8, 0), LocalTime.of(17, 0));
    }

    private static DemandeRendezVous demande(String debut, int minutes) {
        LocalDateTime d = LocalDateTime.parse(debut);
        return new DemandeRendezVous(1L, d, d.plusMinutes(minutes), "Dre Martin");
    }

    @Test
    void demandeValideTraverseToutLaChaine() {
        when(repository.existsByProfessionnelAndStatutNotAndDebutLessThanAndFinGreaterThan(
                anyString(), any(), any(), any())).thenReturn(false);

        assertThatCode(() -> chaine.valider(demande("2026-11-03T09:30", 30))).doesNotThrowAnyException();
    }

    @Test
    void rendezVousDansLePasseEstRefuseSansInterrogerLaBase() {
        assertThatThrownBy(() -> chaine.valider(demande("2026-11-02T09:00", 30)))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("futur");

        // La chaîne s'arrête au premier échec : la règle coûteuse n'est jamais appelée.
        verify(repository, never()).existsByProfessionnelAndStatutNotAndDebutLessThanAndFinGreaterThan(
                anyString(), any(), any(), any());
    }

    @Test
    void finDeSemaineRefusee() {
        assertThatThrownBy(() -> chaine.valider(demande("2026-11-07T10:00", 30)))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("fin de semaine");
    }

    @Test
    void rendezVousQuiDepasseLaFermetureEstRefuse() {
        assertThatThrownBy(() -> chaine.valider(demande("2026-11-03T16:45", 30)))
                .isInstanceOf(RegleMetierException.class)
                .hasMessageContaining("08:00");
    }

    @Test
    void chevauchementRefuse() {
        when(repository.existsByProfessionnelAndStatutNotAndDebutLessThanAndFinGreaterThan(
                "Dre Martin", StatutRendezVous.ANNULE,
                LocalDateTime.parse("2026-11-03T10:00"), LocalDateTime.parse("2026-11-03T09:30"))).thenReturn(true);

        assertThatThrownBy(() -> chaine.valider(demande("2026-11-03T09:30", 30)))
                .isInstanceOf(RegleMetierException.class)
                .extracting("code").isEqualTo("chevauchement");
    }
}
