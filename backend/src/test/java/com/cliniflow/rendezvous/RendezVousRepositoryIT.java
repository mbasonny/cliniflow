package com.cliniflow.rendezvous;

import static org.assertj.core.api.Assertions.assertThat;

import com.cliniflow.PostgresTestcontainer;
import com.cliniflow.patient.PatientRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Tranche de persistance : vraies migrations Flyway sur PostgreSQL 17, requêtes dérivées de Spring Data.
 * Chaque test s'exécute dans une transaction annulée à la fin.
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class RendezVousRepositoryIT implements PostgresTestcontainer {

    @Autowired
    private RendezVousRepository repository;

    @Autowired
    private PatientRepository patients;

    private RendezVous rdv(String debut, String fin, String pro) {
        return new RendezVous(patients.findById(2L).orElseThrow(), LocalDateTime.parse(debut), LocalDateTime.parse(fin),
                "Suivi", pro);
    }

    @Test
    void detecteUnChevauchementPartielMaisPasDesPlagesContigues() {
        repository.save(rdv("2027-03-01T10:00", "2027-03-01T10:30", "Dr Ngono"));

        assertThat(repository.existsByProfessionnelAndStatutNotAndDebutLessThanAndFinGreaterThan("Dr Ngono",
                StatutRendezVous.ANNULE, LocalDateTime.parse("2027-03-01T10:45"), LocalDateTime.parse("2027-03-01T10:15"))).isTrue();
        assertThat(repository.existsByProfessionnelAndStatutNotAndDebutLessThanAndFinGreaterThan("Dr Ngono",
                StatutRendezVous.ANNULE, LocalDateTime.parse("2027-03-01T11:00"), LocalDateTime.parse("2027-03-01T10:30"))).isFalse();
    }

    @Test
    void unRendezVousAnnuleNeBloquePasLAgenda() {
        RendezVous annule = rdv("2027-03-02T10:00", "2027-03-02T10:30", "Dr Ngono");
        annule.annuler();
        repository.save(annule);

        assertThat(repository.existsByProfessionnelAndStatutNotAndDebutLessThanAndFinGreaterThan("Dr Ngono",
                StatutRendezVous.ANNULE, LocalDateTime.parse("2027-03-02T10:30"), LocalDateTime.parse("2027-03-02T10:00"))).isFalse();
    }

    @Test
    void lesProchainsRendezVousIgnorentLesAnnulesEtSontTries() {
        repository.save(rdv("2027-04-02T09:00", "2027-04-02T09:30", "Dre Martin"));
        repository.save(rdv("2027-04-01T09:00", "2027-04-01T09:30", "Dre Martin"));

        List<RendezVous> prochains = repository.findTop6ByFinGreaterThanAndStatutInOrderByDebut(
                LocalDateTime.parse("2027-03-31T00:00"), List.of(StatutRendezVous.PLANIFIE, StatutRendezVous.CONFIRME));

        assertThat(prochains).extracting(r -> r.getDebut().toLocalDate().toString())
                .containsExactly("2027-04-01", "2027-04-02");
    }
}
