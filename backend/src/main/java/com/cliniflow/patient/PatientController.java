package com.cliniflow.patient;

import com.cliniflow.patient.dto.PatientRequest;
import com.cliniflow.patient.dto.PatientResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Le contrôleur reste mince : il traduit HTTP vers le service, sans logique métier. */
@RestController
@RequestMapping("/api/patients")
@Tag(name = "Patients", description = "Identification et fiche administrative des patients")
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Rechercher des patients par nom ou prénom")
    public List<PatientResponse> rechercher(@RequestParam(defaultValue = "") String recherche) {
        return service.rechercher(recherche);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Obtenir la fiche d'un patient")
    public PatientResponse obtenir(@PathVariable Long id) {
        return service.obtenir(id);
    }

    @PostMapping
    @Operation(summary = "Créer un patient")
    public ResponseEntity<PatientResponse> creer(@Valid @RequestBody PatientRequest requete) {
        PatientResponse cree = service.creer(requete);
        return ResponseEntity.created(URI.create("/api/patients/" + cree.id())).body(cree);
    }
}
