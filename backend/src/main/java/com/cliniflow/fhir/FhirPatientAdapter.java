package com.cliniflow.fhir;

import com.cliniflow.fhir.FhirPatient.CodeableConcept;
import com.cliniflow.fhir.FhirPatient.Coding;
import com.cliniflow.fhir.FhirPatient.Communication;
import com.cliniflow.fhir.FhirPatient.ContactPoint;
import com.cliniflow.fhir.FhirPatient.HumanName;
import com.cliniflow.fhir.FhirPatient.Identifier;
import com.cliniflow.patient.Langue;
import com.cliniflow.patient.Patient;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Patron Adaptateur : notre modèle interne (Patient) et le standard FHIR ne parlent pas la
 * même langue. L'adaptateur traduit l'un vers l'autre, de sorte que ni le domaine ni les
 * systèmes externes n'ont à connaître le format de l'autre.
 */
@Component
public class FhirPatientAdapter {

    /** Système d'identifiants fictif pour la démonstration. Un profil provincial fixerait l'URI officielle. */
    static final String SYSTEME_NAM = "https://cliniflow.dev/fhir/NamingSystem/nam-quebec";

    public FhirPatient adapter(Patient p) {
        List<ContactPoint> telecom = new ArrayList<>();
        if (p.getTelephone() != null) {
            telecom.add(new ContactPoint("phone", p.getTelephone()));
        }
        if (p.getCourriel() != null) {
            telecom.add(new ContactPoint("email", p.getCourriel()));
        }

        String codeLangue = p.getLanguePreferee() == Langue.EN ? "en-CA" : "fr-CA";

        return new FhirPatient(
                "Patient",
                String.valueOf(p.getId()),
                List.of(new Identifier(SYSTEME_NAM, p.getNumeroAssuranceMaladie())),
                List.of(new HumanName("official", p.getNom(), List.of(p.getPrenom()))),
                telecom,
                p.getDateNaissance().toString(),
                List.of(new Communication(new CodeableConcept(List.of(new Coding("urn:ietf:bcp:47", codeLangue))), true)));
    }
}
