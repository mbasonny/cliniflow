package com.cliniflow.demo;

import static org.assertj.core.api.Assertions.assertThat;

import com.cliniflow.appel.AppelRepository;
import com.cliniflow.avis.AvisRepository;
import com.cliniflow.patient.PatientRepository;
import com.cliniflow.rendezvous.RendezVousRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Démarre l'application comme en démonstration (données relatives activées) sur une base vierge dédiée :
 * le jeu de données doit se créer sans erreur, avec ses avis rattachés aux rendez-vous du même lot.
 */
@SpringBootTest(properties = "cliniflow.demo.donnees-relatives=true")
@ActiveProfiles("test")
@Testcontainers
class DonneesDemonstrationIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:17-alpine");

    @Autowired PatientRepository patients;
    @Autowired RendezVousRepository rendezVous;
    @Autowired AppelRepository appels;
    @Autowired AvisRepository avis;

    @Test
    void creeUnJeuDeDonneesCompletAuDemarrage() {
        assertThat(patients.count()).isGreaterThanOrEqualTo(10);
        assertThat(rendezVous.count()).isGreaterThan(3);
        assertThat(appels.count()).isGreaterThan(0);
        assertThat(avis.findAll()).isNotEmpty()
                .allSatisfy(a -> assertThat(rendezVous.existsById(a.getRendezVousId())).isTrue());
    }
}
