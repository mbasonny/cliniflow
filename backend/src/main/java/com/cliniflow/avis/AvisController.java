package com.cliniflow.avis;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/avis")
@Tag(name = "Avis aux patients", description = "Journal des courriels et SMS envoyés")
public class AvisController {

    private final AvisService service;

    public AvisController(AvisService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Derniers avis envoyés, ou ceux d'un rendez-vous")
    public List<AvisResponse> lister(@RequestParam(required = false) Long rendezVousId) {
        return service.lister(rendezVousId);
    }
}
