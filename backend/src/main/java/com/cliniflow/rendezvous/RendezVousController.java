package com.cliniflow.rendezvous;

import com.cliniflow.config.AccesPatient;
import com.cliniflow.rendezvous.dto.Disponibilite;
import com.cliniflow.rendezvous.dto.RendezVousRequest;
import com.cliniflow.rendezvous.dto.RendezVousResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/rendez-vous")
@Tag(name = "Rendez-vous", description = "Planification, confirmation et annulation")
public class RendezVousController {

    private final RendezVousService service;
    private final AccesPatient accesPatient;
    private final Clock horloge;

    public RendezVousController(RendezVousService service, AccesPatient accesPatient, Clock horloge) {
        this.service = service;
        this.accesPatient = accesPatient;
        this.horloge = horloge;
    }

    @GetMapping
    @Operation(summary = "Lister les rendez-vous d'un patient ou d'une journée")
    public List<RendezVousResponse> lister(
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Authentication auth) {
        Long patientAutorise = accesPatient.patientAutorise(auth, patientId);
        if (patientAutorise != null) {
            return service.listerPourPatient(patientAutorise);
        }
        // La journée par défaut est celle de la clinique, pas celle du fuseau du serveur (souvent UTC).
        return service.listerDuJour(date != null ? date : LocalDate.now(horloge));
    }

    @PostMapping
    @Operation(summary = "Planifier un rendez-vous")
    public ResponseEntity<RendezVousResponse> planifier(@Valid @RequestBody RendezVousRequest requete,
                                                        Authentication auth) {
        accesPatient.patientAutorise(auth, requete.patientId());
        RendezVousResponse cree = service.planifier(requete);
        return ResponseEntity.created(URI.create("/api/rendez-vous/" + cree.id())).body(cree);
    }

    @PostMapping("/{id}/confirmation")
    @Operation(summary = "Confirmer un rendez-vous et prévenir le patient")
    public RendezVousResponse confirmer(@PathVariable Long id) {
        // Réservé au personnel par SecuriteConfig.
        return service.confirmer(id);
    }

    @PostMapping("/{id}/completion")
    @Operation(summary = "Marquer un rendez-vous comme complété")
    public RendezVousResponse completer(@PathVariable Long id) {
        return service.completer(id);
    }

    @GetMapping("/disponibilites")
    @Operation(summary = "Plages libres de 30 minutes pour une journée")
    public List<Disponibilite> disponibilites(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String professionnel) {
        return service.disponibilites(date, professionnel);
    }

    /** Pour un patient, patientAutorise renvoie son propre dossier; le service vérifie que le rendez-vous lui appartient. */
    @PostMapping("/{id}/annulation")
    @Operation(summary = "Annuler un rendez-vous")
    public RendezVousResponse annuler(@PathVariable Long id, Authentication auth) {
        Long restreintAuPatient = accesPatient.patientAutorise(auth, null);
        return service.annuler(id, restreintAuPatient);
    }
}
