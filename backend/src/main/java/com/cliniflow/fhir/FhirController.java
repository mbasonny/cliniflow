package com.cliniflow.fhir;

import com.cliniflow.patient.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/fhir")
@Tag(name = "FHIR", description = "Interopérabilité HL7 FHIR R4")
public class FhirController {

    static final String FHIR_JSON = "application/fhir+json";

    private final PatientService patientService;
    private final FhirPatientAdapter adaptateur;

    public FhirController(PatientService patientService, FhirPatientAdapter adaptateur) {
        this.patientService = patientService;
        this.adaptateur = adaptateur;
    }

    @GetMapping(path = "/Patient/{id}", produces = FHIR_JSON)
    @Transactional(readOnly = true)
    @Operation(summary = "Lire un patient au format FHIR R4")
    public FhirPatient lirePatient(@PathVariable Long id) {
        return adaptateur.adapter(patientService.trouver(id));
    }
}
