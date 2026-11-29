package com.cliniflow.fhir;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/**
 * Sous-ensemble de la ressource FHIR R4 Patient (https://hl7.org/fhir/R4/patient.html).
 * On n'utilise pas la bibliothèque HAPI FHIR ici pour garder le projet léger;
 * dans un vrai système, HAPI fournit les modèles complets et la validation des profils.
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record FhirPatient(
        String resourceType,
        String id,
        List<Identifier> identifier,
        List<HumanName> name,
        List<ContactPoint> telecom,
        String birthDate,
        List<Communication> communication) {

    public record Identifier(String system, String value) {
    }

    public record HumanName(String use, String family, List<String> given) {
    }

    public record ContactPoint(String system, String value) {
    }

    public record Communication(CodeableConcept language, boolean preferred) {
    }

    public record CodeableConcept(List<Coding> coding) {
    }

    public record Coding(String system, String code) {
    }
}
