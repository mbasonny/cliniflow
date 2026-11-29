package com.cliniflow.rendezvous;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cliniflow.commun.RegleMetierException;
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
import org.mockito.InjectMocks;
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

    @InjectMocks
    private RendezVousService service;

    @Captor
    private ArgumentCaptor<RendezVousConfirmeEvent> evenementCapture;

    private Patient julie;

    @BeforeEach
    void preparer() {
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
        RendezVousConfirmeEvent e = evenementCapture.getValue();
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
}
