package com.cliniflow.demo;

import com.cliniflow.appel.Appel;
import com.cliniflow.appel.AppelRepository;
import com.cliniflow.avis.AvisService;
import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.ComposeurMessage;
import com.cliniflow.contrats.Masquage;
import com.cliniflow.contrats.NotificationEnvoyee;
import com.cliniflow.contrats.StatutEnvoi;
import com.cliniflow.patient.Langue;
import com.cliniflow.patient.Patient;
import com.cliniflow.patient.PatientRepository;
import com.cliniflow.rendezvous.EvenementsRendezVous;
import com.cliniflow.rendezvous.RendezVous;
import com.cliniflow.rendezvous.RendezVousRepository;
import com.cliniflow.triage.EtatConscience;
import com.cliniflow.triage.Orientation;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Données de démonstration datées autour d'aujourd'hui (les migrations Flyway, elles, restent fixes).
 * Exécuté une seule fois : si la base contient déjà des rendez-vous à venir, rien n'est ajouté.
 * Toutes les personnes sont fictives ; les numéros 555 et les domaines example.com ne sont pas attribués.
 */
@Component
@ConditionalOnProperty(prefix = "cliniflow.demo", name = "donnees-relatives", havingValue = "true")
public class DonneesDemonstration implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DonneesDemonstration.class);

    private final PatientRepository patients;
    private final RendezVousRepository rendezVous;
    private final AppelRepository appels;
    private final AvisService avis;
    private final Clock horloge;

    public DonneesDemonstration(PatientRepository patients, RendezVousRepository rendezVous, AppelRepository appels,
                                AvisService avis, Clock horloge) {
        this.patients = patients;
        this.rendezVous = rendezVous;
        this.appels = appels;
        this.avis = avis;
        this.horloge = horloge;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        LocalDate aujourdhui = LocalDate.now(horloge);
        if (!rendezVous.findByDebutGreaterThanEqualAndDebutLessThanOrderByDebut(
                aujourdhui.atStartOfDay(), aujourdhui.plusDays(30).atStartOfDay()).isEmpty()) {
            log.info("Données de démonstration déjà présentes");
            return;
        }
        List<Patient> p = new ArrayList<>(patients.findAll());
        p.addAll(patients.saveAll(List.of(
                new Patient("Mballa", "Aïcha", LocalDate.of(1988, 2, 17), "MBAA88521712", "aicha.mballa@example.com", "514-555-0188", Langue.FR),
                new Patient("Bouchard", "Gilles", LocalDate.of(1949, 10, 8), "BOUG49100815", null, "418-555-0163", Langue.FR),
                new Patient("Fotso", "Brice", LocalDate.of(1995, 5, 23), "FOTB95052314", "brice.fotso@example.com", null, Langue.FR),
                new Patient("Wilson", "Grace", LocalDate.of(1979, 12, 1), "WILG79620119", "grace.wilson@example.com", "438-555-0175", Langue.EN),
                new Patient("Pelletier", "Chloé", LocalDate.of(2001, 12, 19), "PELC01621918", "chloe.p@example.com", "581-555-0144", Langue.FR),
                new Patient("Nkodo", "Samuel", LocalDate.of(2019, 3, 30), "NKOS19033011", "famille.nkodo@example.com", "450-555-0122", Langue.FR))));

        creerRendezVous(p, aujourdhui);
        creerAppels(p, aujourdhui);
        log.info("Données de démonstration créées autour du {}", aujourdhui);
    }

    private void creerRendezVous(List<Patient> p, LocalDate aujourdhui) {
        String[] motifs = {"Suivi de diabète", "Renouvellement d'ordonnance", "Vaccination", "Suivi de grossesse",
                "Douleur lombaire", "Bilan annuel", "Contrôle de tension artérielle", "Résultats de laboratoire"};
        String[] pros = {"Dre Martin", "Dr Ngono", "Inf. Bouchard", "Dre Tremblay-Essomba"};
        LocalDate jour = aujourdhui;
        int n = 0;
        for (int j = 0; j < 6; j++) {
            jour = prochainJourOuvrable(jour, j == 0);
            for (int k = 0; k < 7; k++) {
                LocalDateTime debut = jour.atTime(LocalTime.of(8, 30).plusMinutes(60L * k));
                // Le dossier 1 (patient.demo) est réservé au rendez-vous explicite plus bas : son portail reste lisible.
                Patient patient = p.get(1 + (n + j) % (p.size() - 1));
                RendezVous rdv = new RendezVous(patient, debut, debut.plusMinutes(30), motifs[n % motifs.length], pros[k % pros.length]);
                if (k % 3 == 0) {
                    rdv.rattacherAuTriage(null, 3 + (k % 3));
                }
                boolean passe = debut.isBefore(LocalDateTime.now(horloge));
                if (passe || k % 2 == 0) {
                    rdv.confirmer();
                }
                if (passe && k % 2 == 1) {
                    rdv.completer();
                } else if (!passe && n % 9 == 4) {
                    rdv = annulerApres(rdv);
                }
                RendezVous enregistre = rendezVous.save(rdv);
                if (enregistre.getStatut().name().equals("CONFIRME") && j < 2) {
                    avisDeConfirmation(enregistre);
                }
                n++;
            }
        }
        // Rendez-vous à venir pour le compte patient.demo (Julie Tremblay, dossier 1).
        LocalDate demain = prochainJourOuvrable(aujourdhui, false);
        RendezVous julie = new RendezVous(p.get(0), demain.atTime(15, 0), demain.atTime(15, 30), "Suivi de diabète", "Dre Martin");
        julie.confirmer();
        avisDeConfirmation(rendezVous.save(julie));
    }

    private static RendezVous annulerApres(RendezVous rdv) {
        if (rdv.getStatut().name().equals("PLANIFIE")) {
            rdv.annuler();
        }
        return rdv;
    }

    private void avisDeConfirmation(RendezVous rdv) {
        var evenement = EvenementsRendezVous.confirme(rdv, horloge);
        var message = ComposeurMessage.composer(evenement);
        if (evenement.courriel() != null) {
            avis.enregistrerDansTransaction(notification(evenement.evenementId(), rdv, Canal.COURRIEL,
                    Masquage.courriel(evenement.courriel()), message.sujet(), message.corps()));
        }
        if (evenement.telephone() != null) {
            avis.enregistrerDansTransaction(notification(evenement.evenementId(), rdv, Canal.SMS,
                    Masquage.telephone(evenement.telephone()), message.sujet(), message.corps()));
        }
    }

    private NotificationEnvoyee notification(UUID evenementId, RendezVous rdv, Canal canal, String destinataire,
                                             String sujet, String corps) {
        return new NotificationEnvoyee(evenementId, rdv.getId(), rdv.getPatient().getId(), canal, destinataire, sujet,
                corps, StatutEnvoi.ENVOYE, "sandbox-seed", "seed-" + UUID.randomUUID(), null, Instant.now(horloge));
    }

    private void creerAppels(List<Patient> p, LocalDate aujourdhui) {
        ZonedDateTime maintenant = ZonedDateTime.now(horloge);
        // Avant 10 h, on place les appels de démonstration la veille pour qu'ils soient tous dans le passé.
        LocalDate jour = maintenant.getHour() < 10 ? aujourdhui.minusDays(1) : aujourdhui;
        Object[][] scenarios = {
                {"Fièvre et toux depuis 3 jours", 34, 96, 97, 38.6, 3, EtatConscience.ALERTE, 4, Orientation.CONSULTATION_24_48H},
                {"Difficulté à respirer", 67, 124, 89, 37.9, 6, EtatConscience.ALERTE, 2, Orientation.URGENCE},
                {"Mal de gorge", 25, 78, 99, 37.4, 2, EtatConscience.ALERTE, 5, Orientation.AUTOSOINS},
                {"Nourrisson fiévreux", 0, 150, 97, 38.4, 2, EtatConscience.ALERTE, 2, Orientation.URGENCE},
                {"Douleur abdominale intense", 41, 104, 98, 37.2, 8, EtatConscience.ALERTE, 3, Orientation.URGENCE},
                {"Entorse à la cheville", 19, 82, 99, 36.8, 5, EtatConscience.ALERTE, 4, Orientation.CONSULTATION_24_48H},
                {"Rhume", 52, 74, 98, 37.1, 1, EtatConscience.ALERTE, 5, Orientation.AUTOSOINS},
                {"Confusion soudaine", 81, 98, 93, 37.0, 0, EtatConscience.CONFUS, 2, Orientation.URGENCE}};
        String[] infirmieres = {"infirmier.demo", "inf.lavoie", "infirmier.demo", "inf.essomba"};
        for (int i = 0; i < scenarios.length; i++) {
            Object[] s = scenarios[i];
            Instant recuLe = jour.atTime(8, 5).plusMinutes(47L * i).atZone(horloge.getZone()).toInstant();
            Patient patient = i % 2 == 0 ? p.get(i % p.size()) : null;
            String nom = patient != null ? patient.nomComplet() : "Appelant anonyme " + (i + 1);
            appels.save(new Appel(recuLe, patient, nom, "514-555-01" + (10 + i), (String) s[0], null,
                    (int) s[1], (int) s[2], (int) s[3], (double) s[4], (int) s[5], (EtatConscience) s[6], (int) s[7],
                    (Orientation) s[8], infirmieres[i % infirmieres.length]));
        }
    }

    static LocalDate prochainJourOuvrable(LocalDate depuis, boolean inclure) {
        LocalDate jour = inclure ? depuis : depuis.plusDays(1);
        while (jour.getDayOfWeek() == DayOfWeek.SATURDAY || jour.getDayOfWeek() == DayOfWeek.SUNDAY) {
            jour = jour.plusDays(1);
        }
        return jour;
    }
}
