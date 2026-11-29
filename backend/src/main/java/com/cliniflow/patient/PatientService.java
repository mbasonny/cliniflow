package com.cliniflow.patient;

import com.cliniflow.commun.RegleMetierException;
import com.cliniflow.commun.RessourceIntrouvableException;
import com.cliniflow.patient.dto.PatientRequest;
import com.cliniflow.patient.dto.PatientResponse;
import java.util.List;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class PatientService {

    private static final int RESULTATS_MAX = 50;

    private final PatientRepository repository;

    /** Injection par constructeur : dépendance explicite, facile à remplacer par un mock. */
    public PatientService(PatientRepository repository) {
        this.repository = repository;
    }

    public List<PatientResponse> rechercher(String texte) {
        String filtre = texte == null ? "" : texte.trim();
        return repository.rechercher(filtre, PageRequest.of(0, RESULTATS_MAX)).stream()
                .map(PatientResponse::depuis)
                .toList();
    }

    /**
     * La fiche d'un patient change rarement et elle est lue à chaque rendez-vous :
     * c'est un bon candidat pour le cache Redis. Une fiche absente n'est pas mise en cache.
     */
    @Cacheable(cacheNames = "patients", key = "#id")
    public PatientResponse obtenir(Long id) {
        return PatientResponse.depuis(trouver(id));
    }

    /** Utilisée par les autres domaines (rendez-vous, FHIR) qui ont besoin de l'entité. */
    public Patient trouver(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RessourceIntrouvableException("Patient", id));
    }

    @Transactional
    public PatientResponse creer(PatientRequest requete) {
        if (repository.existsByNumeroAssuranceMaladie(requete.numeroAssuranceMaladie())) {
            throw new RegleMetierException("patient-doublon",
                    "Un patient possède déjà ce numéro d'assurance maladie.");
        }
        Patient patient = new Patient(requete.nom(), requete.prenom(), requete.dateNaissance(),
                requete.numeroAssuranceMaladie(), requete.courriel(), requete.telephone(),
                requete.languePreferee());
        return PatientResponse.depuis(repository.save(patient));
    }
}
