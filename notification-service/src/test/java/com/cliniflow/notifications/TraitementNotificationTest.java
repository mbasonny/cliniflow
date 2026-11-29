package com.cliniflow.notifications;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.NotificationEnvoyee;
import com.cliniflow.contrats.RendezVousConfirme;
import com.cliniflow.contrats.StatutEnvoi;
import com.cliniflow.notifications.canaux.CanalCourrielSandbox;
import com.cliniflow.notifications.canaux.CanalNotification;
import com.cliniflow.notifications.canaux.CanalSmsSandbox;
import com.cliniflow.notifications.canaux.FabriqueCanaux;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class TraitementNotificationTest {

    private final PublicateurComptesRendus publicateur = mock(PublicateurComptesRendus.class);
    private final SimpleMeterRegistry metriques = new SimpleMeterRegistry();
    private RegistreIdempotenceMemoire registre;
    private TraitementNotification traitement;

    @BeforeEach
    void preparer() {
        registre = new RegistreIdempotenceMemoire(100);
        traitement = avecCanaux(List.of(new CanalCourrielSandbox(), new CanalSmsSandbox()));
    }

    private TraitementNotification avecCanaux(List<CanalNotification> canaux) {
        return new TraitementNotification(new FabriqueCanaux(canaux), registre, publicateur, metriques,
                Clock.fixed(Instant.parse("2026-11-29T12:00:00Z"), ZoneOffset.UTC));
    }

    private static RendezVousConfirme evenement(String courriel, String telephone) {
        return new RendezVousConfirme(UUID.randomUUID(), 10L, 1L, "Julie", courriel, telephone, "FR",
                LocalDateTime.of(2026, 12, 3, 9, 30), "Dre Martin", Instant.now());
    }

    @Test
    void envoieSurLesDeuxCanauxEtPublieLesComptesRendusMasques() {
        var resultat = traitement.traiter(evenement("julie.tremblay@example.com", "514-555-0101"));

        assertThat(resultat.statut()).isEqualTo(TraitementNotification.Statut.TRAITE);
        assertThat(resultat.envois()).extracting(NotificationEnvoyee::canal).containsExactly(Canal.COURRIEL, Canal.SMS);
        assertThat(resultat.envois()).extracting(NotificationEnvoyee::destinataireMasque)
                .containsExactly("j***@example.com", "***-***-0101");
        verify(publicateur, times(2)).publier(any());
        assertThat(metriques.counter("cliniflow.notifications.envoyees", "canal", "SMS", "statut", "ENVOYE").count())
                .isEqualTo(1.0);
    }

    @Test
    void unEvenementReluNEstPasRenvoye() {
        var e = evenement("julie@example.com", null);
        traitement.traiter(e);

        var deuxieme = traitement.traiter(e);

        assertThat(deuxieme.statut()).isEqualTo(TraitementNotification.Statut.DOUBLON);
        verify(publicateur, times(1)).publier(any());
    }

    @Test
    void unCanalEnPanneNEmpechePasLAutre() {
        CanalNotification enPanne = mock(CanalNotification.class);
        when(enPanne.type()).thenReturn(Canal.COURRIEL);
        when(enPanne.envoyer(any())).thenThrow(new IllegalStateException("SMTP indisponible"));
        traitement = avecCanaux(List.of(enPanne, new CanalSmsSandbox()));

        var resultat = traitement.traiter(evenement("julie@example.com", "514-555-0101"));

        assertThat(resultat.envois()).extracting(NotificationEnvoyee::statut)
                .containsExactly(StatutEnvoi.ECHEC, StatutEnvoi.ENVOYE);
        assertThat(resultat.envois().get(0).erreur()).isEqualTo("SMTP indisponible");
    }

    @Test
    void siToutEchoueOnLeveUneExceptionPourReessayerEtOnNeMarquePasLEvenement() {
        var e = evenement("refus@invalid.example", null);

        assertThatThrownBy(() -> traitement.traiter(e)).isInstanceOf(EnvoiImpossibleException.class);
        assertThat(registre.dejaTraite(e.evenementId())).isFalse();
        ArgumentCaptor<NotificationEnvoyee> capture = ArgumentCaptor.forClass(NotificationEnvoyee.class);
        verify(publicateur).publier(capture.capture());
        assertThat(capture.getValue().statut()).isEqualTo(StatutEnvoi.ECHEC);
    }

    @Test
    void unEvenementIncompletEstRejeteSansEnvoi() {
        var sansCoordonnees = evenement(null, " ");
        var sansIdentifiant = new RendezVousConfirme(null, 1L, 1L, "A", "a@example.com", null, "FR",
                LocalDateTime.now(), "Dr Ngono", Instant.now());

        assertThatThrownBy(() -> traitement.traiter(sansCoordonnees)).isInstanceOf(EvenementInvalideException.class);
        assertThatThrownBy(() -> traitement.traiter(sansIdentifiant)).isInstanceOf(EvenementInvalideException.class);
        verify(publicateur, never()).publier(any());
    }
}
