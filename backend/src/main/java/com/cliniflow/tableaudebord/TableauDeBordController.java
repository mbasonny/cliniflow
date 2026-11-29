package com.cliniflow.tableaudebord;

import com.cliniflow.appel.AppelService;
import com.cliniflow.appel.dto.AppelResponse;
import com.cliniflow.avis.AvisRepository;
import com.cliniflow.patient.PatientRepository;
import com.cliniflow.rendezvous.RendezVousService;
import com.cliniflow.rendezvous.StatutRendezVous;
import com.cliniflow.rendezvous.dto.RendezVousResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Indicateurs du jour pour l'écran d'accueil de la console du personnel. */
@RestController
@Tag(name = "Tableau de bord", description = "Indicateurs du jour")
public class TableauDeBordController {

    private final PatientRepository patients;
    private final RendezVousService rendezVous;
    private final AppelService appels;
    private final AvisRepository avis;
    private final Clock horloge;

    public TableauDeBordController(PatientRepository patients, RendezVousService rendezVous, AppelService appels,
                                   AvisRepository avis, Clock horloge) {
        this.patients = patients;
        this.rendezVous = rendezVous;
        this.appels = appels;
        this.avis = avis;
        this.horloge = horloge;
    }

    public record TableauDeBord(LocalDate date, long patients, int rendezVousDuJour, long rendezVousConfirmes,
                                int appelsDuJour, long appelsUrgents, Map<Integer, Long> appelsParNiveau,
                                long avisDernieres24h, List<RendezVousResponse> prochainsRendezVous,
                                List<AppelResponse> derniersAppels) {
    }

    @GetMapping("/api/tableau-de-bord")
    @Transactional(readOnly = true)
    @Operation(summary = "Indicateurs du jour")
    public TableauDeBord tableauDeBord() {
        LocalDate aujourdhui = LocalDate.now(horloge);
        List<RendezVousResponse> rdv = rendezVous.listerDuJour(aujourdhui);
        List<AppelResponse> appelsDuJour = appels.listerDuJour(aujourdhui);
        Map<Integer, Long> parNiveau = appelsDuJour.stream()
                .collect(Collectors.groupingBy(AppelResponse::niveau, TreeMap::new, Collectors.counting()));

        return new TableauDeBord(aujourdhui, patients.count(), rdv.size(),
                rdv.stream().filter(r -> r.statut() == StatutRendezVous.CONFIRME).count(),
                appelsDuJour.size(), appelsDuJour.stream().filter(a -> a.niveau() <= 2).count(), parNiveau,
                avis.countByTraiteLeGreaterThanEqual(Instant.now(horloge).minus(Duration.ofHours(24))),
                rendezVous.prochains(),
                appelsDuJour.stream().limit(5).toList());
    }
}
