package com.cliniflow.rapport;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rapports")
@Tag(name = "Rapports", description = "Indicateurs pour la gestion")
public class RapportController {

    private final RapportRepository repository;
    private final Clock horloge;

    public RapportController(RapportRepository repository, Clock horloge) {
        this.repository = repository;
        this.horloge = horloge;
    }

    /** La fin est incluse pour l'utilisateur (« jusqu'au 30 novembre »), donc on prend minuit le lendemain. */
    @GetMapping("/appels-par-niveau")
    @Operation(summary = "Répartition des appels par niveau de priorité sur une période")
    public List<AppelsParNiveau> appelsParNiveau(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate debut,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fin) {
        var zone = horloge.getZone();
        return repository.appelsParNiveau(
                debut.atStartOfDay(zone).toOffsetDateTime(),
                fin.plusDays(1).atStartOfDay(zone).toOffsetDateTime());
    }
}
