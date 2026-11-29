package com.cliniflow.rendezvous;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cliniflow.appel.Appel;
import com.cliniflow.appel.AppelRepository;
import com.cliniflow.clinique.ProprietesClinique;
import com.cliniflow.commun.RegleMetierException;
import com.cliniflow.contrats.RendezVousConfirme;
import com.cliniflow.rendezvous.dto.Disponibilite;
import com.cliniflow.triage.EtatConscience;
import com.cliniflow.triage.Orientation;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import com.cliniflow.commun.RessourceIntrouvableException;
import com.cliniflow.patient.Langue;
import com.cliniflow.patient.Patient;
import com.cliniflow.patient.PatientService;
import com.cliniflow.rendezvous.dto.RendezVousRequest;
import com.cliniflow.rendezvous.dto.RendezVousResponse;
import com.cliniflow.rendezvous.validation.DemandeRendezVous;
import com.cliniflow.rendezvous.validation.RegleRendezVous;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class RendezVousServiceTest {

    @Mock
    private RendezVousRepository repository;
    @Mock
    private PatientService patientService;
    @Mock
    private RegleRendezVous chaineValidation;
    @Mock
    private ApplicationEventPublisher evenements;

    @Mock
    private AppelRepository appels;

    private RendezVousService service;

    @Captor
    private ArgumentCaptor<RendezVousConfirme> evenementCapture;

    /** Lundi 2 novembre 2026, 10 h, heure de Montréal. */
    private static final Clock HORLOGE = Clock.fixed(Instant.parse("2026-11-02T15:00:00Z"), ZoneId.of("America/Toronto"));
    private static final ProprietesClinique CLINIQUE = new ProprietesClinique("Test", LocalTime.of(8, 0),
            LocalTime.of(12, 0), List.of("Dre Martin", "Dr Ngono"));

    private Patient julie;

    @BeforeEach
    void preparer() {
        service = new RendezVousService(repository, patientService, appels, chaineValidation, evenements, CLINIQUE, HORLOGE);
        julie = new Patient("Tremblay", "Julie", LocalDate.of(1985, 4, 12), "TREJ85541218",
                "julie.tremblay@example.com", "514-555-0101", Langue.FR);
        // L'identifiant est normalement généré par la base : on le fixe pour le test.
        ReflectionTestUtils.setField(julie, "id", 1L);
    }

    private RendezVous rendezVousPlanifie() {
        RendezVous rdv = new RendezVous(julie, LocalDateTime.parse("2026-11-03T09:30"),
                LocalDateTime.parse("2026-11-03T10:00"), "Suivi", "Dre Martin");
        ReflectionTestUtils.setField(rdv, "id", 10L);
        return rdv;
    }

    @Test
    void planifierCalculeLaFinEtPasseParLaChaine() {
        when(patientService.trouver(1L)).thenReturn(julie);
        when(repository.save(any(RendezVous.class))).thenAnswer(i -> i.getArgument(0));

        RendezVousResponse r = service.planifier(new RendezVousRequest(1L,
                LocalDateTime.parse("2026-11-03T09:30"), 30, "Suivi", "Dre Martin"));

        assertThat(r.fin()).isEqualTo(LocalDateTime.parse("2026-11-03T10:00"));
        assertThat(r.statut()).isEqualTo(StatutRendezVous.PLANIFIE);
        verify(chaineValidation).valider(new DemandeRendezVous(1L,
                LocalDateTime.parse("2026-11-03T09:30"), LocalDateTime.parse("2026-11-03T10:00"), "Dre Martin"));
    }

    @Test
    void confirmerPublieUnEvenementCompletPourLaNotification() {
        when(repository.findById(10L)).thenReturn(Optional.of(rendezVousPlanifie()));

        RendezVousResponse r = service.confirmer(10L);

        assertThat(r.statut()).isEqualTo(StatutRendezVous.CONFIRME);
        verify(evenements).publishEvent(evenementCapture.capture());
        RendezVousConfirme e = evenementCapture.getValue();
        assertThat(e.rendezVousId()).isEqualTo(10L);
        assertThat(e.patientPrenom()).isEqualTo("Julie");
        assertThat(e.langue()).isEqualTo("FR");
        assertThat(e.evenementId()).isNotNull();
    }

    @Test
    void unRendezVousAnnuleNePeutPasEtreConfirme() {
        RendezVous rdv = rendezVousPlanifie();
        rdv.annuler();
        when(repository.findById(10L)).thenReturn(Optional.of(rdv));

        assertThatThrownBy(() -> service.confirmer(10L)).isInstanceOf(RegleMetierException.class);
        // any(Object.class) cible la surcharge publishEvent(Object) réellement appelée par le service.
        verify(evenements, never()).publishEvent(any(Object.class));
    }

    @Test
    void unPatientNePeutPasAnnulerLeRendezVousDUnAutre() {
        when(repository.findById(10L)).thenReturn(Optional.of(rendezVousPlanifie()));

        assertThatThrownBy(() -> service.annuler(10L, 99L)).isInstanceOf(RessourceIntrouvableException.class);
    }

    @Test
    void lePersonnelPeutAnnuler() {
        when(repository.findById(10L)).thenReturn(Optional.of(rendezVousPlanifie()));

        assertThat(service.annuler(10L, null).statut()).isEqualTo(StatutRendezVous.ANNULE);
    }

    @Test
    void unRendezVousIssuDUnAppelRepriseLeNiveauDeTriage() {
        Appel appel = new Appel(Instant.now(), julie, "Julie Tremblay", "514-555-0101", "Fièvre", null,
                34, 90, 98, 38.5, 2, EtatConscience.ALERTE, 4, Orientation.CONSULTATION_24_48H, "infirmier.demo");
        ReflectionTestUtils.setField(appel, "id", 5L);
        when(patientService.trouver(1L)).thenReturn(julie);
        when(appels.findById(5L)).thenReturn(Optional.of(appel));
        when(repository.save(any(RendezVous.class))).thenAnswer(i -> i.getArgument(0));

        RendezVousResponse r = service.planifier(new RendezVousRequest(1L,
                LocalDateTime.parse("2026-11-03T09:30"), 30, "Suivi de l'appel", "Dre Martin", 5L));

        assertThat(r.niveauTriage()).isEqualTo(4);
    }

    @Test
    void completerUnRendezVousConfirme() {
        RendezVous rdv = rendezVousPlanifie();
        rdv.confirmer();
        when(repository.findById(10L)).thenReturn(Optional.of(rdv));

        assertThat(service.completer(10L).statut()).isEqualTo(StatutRendezVous.COMPLETE);
    }

    @Test
    void lesDisponibilitesExcluentLesPlagesPrisesEtPassees() {
        RendezVous pris = new RendezVous(julie, LocalDateTime.parse("2026-11-02T11:00"),
                LocalDateTime.parse("2026-11-02T11:30"), "Suivi", "Dre Martin");
        when(repository.findByDebutGreaterThanEqualAndDebutLessThanOrderByDebut(any(), any())).thenReturn(List.of(pris));

        List<Disponibilite> libres = service.disponibilites(LocalDate.of(2026, 11, 2), "Dre Martin");

        // Il est 10 h : restent 10 h 30, 11 h 30 (11 h est pris).
        assertThat(libres).extracting(d -> d.debut().toLocalTime().toString()).containsExactly("10:30", "11:30");
    }

    @Test
    void aucuneDisponibiliteLaFinDeSemaine() {
        assertThat(service.disponibilites(LocalDate.of(2026, 11, 7), null)).isEmpty();
    }
}
