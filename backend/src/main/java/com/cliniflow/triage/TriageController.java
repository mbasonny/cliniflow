package com.cliniflow.triage;

import com.cliniflow.triage.dto.EvaluationTriageRequest;
import com.cliniflow.triage.dto.EvaluationTriageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/triage")
@Tag(name = "Triage", description = "Aide à la décision pour la priorité de prise en charge")
public class TriageController {

    private final TriageService service;

    public TriageController(TriageService service) {
        this.service = service;
    }

    @PostMapping("/evaluation")
    @Operation(summary = "Évaluer le niveau de priorité à partir des signes rapportés")
    public EvaluationTriageResponse evaluer(@Valid @RequestBody EvaluationTriageRequest signes) {
        return service.evaluer(signes);
    }
}
