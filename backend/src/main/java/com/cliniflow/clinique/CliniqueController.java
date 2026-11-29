package com.cliniflow.clinique;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Clinique", description = "Heures d'ouverture et professionnels")
public class CliniqueController {

    private final ProprietesClinique clinique;

    public CliniqueController(ProprietesClinique clinique) {
        this.clinique = clinique;
    }

    @GetMapping("/api/clinique")
    @Operation(summary = "Informations sur la clinique (heures, professionnels)")
    public ProprietesClinique clinique() {
        return clinique;
    }
}
