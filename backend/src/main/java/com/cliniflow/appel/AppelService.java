package com.cliniflow.appel;

import com.cliniflow.appel.dto.AppelRequest;
import com.cliniflow.appel.dto.AppelResponse;
import com.cliniflow.patient.Patient;
import com.cliniflow.patient.PatientService;
import com.cliniflow.triage.TriageService;
import com.cliniflow.triage.dto.EvaluationTriageRequest;
import com.cliniflow.triage.dto.EvaluationTriageResponse;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Orchestration d'un appel : évaluer, consigner, répondre.
 * La règle clinique reste dans TriageService; ce service ne fait que coordonner.
 */
@Service
@Transactional(readOnly = true)
public class AppelService {

    private final AppelRepository repository;
    private final TriageService triageService;
    private final PatientService patientService;
    private final Clock horloge;

    public AppelService(AppelRepository repository, TriageService triageService,
                        PatientService patientService, Clock horloge) {
        this.repository = repository;
        this.triageService = triageService;
        this.patientService = patientService;
        this.horloge = horloge;
    }

    @Transactional
    public AppelResponse consigner(AppelRequest requete, String infirmiere) {
        Patient patient = requete.patientId() == null ? null : patientService.trouver(requete.patientId());
        EvaluationTriageRequest s = requete.evaluation();
        EvaluationTriageResponse resultat = triageService.evaluer(s);

        Appel appel = new Appel(Instant.now(horloge), patient, requete.nomAppelant(), requete.telephoneAppelant(),
                requete.motif(), requete.notes(), s.age(), s.frequenceCardiaque(), s.saturationOxygene(),
                s.temperature(), s.douleur(), s.etatConscience(), resultat.niveau(), resultat.orientation(),
                infirmiere);
        return AppelResponse.depuis(repository.save(appel));
    }

    public List<AppelResponse> listerDuJour(LocalDate jour) {
        var zone = horloge.getZone();
        Instant debut = jour.atStartOfDay(zone).toInstant();
        Instant fin = jour.plusDays(1).atStartOfDay(zone).toInstant();
        return repository.findByRecuLeGreaterThanEqualAndRecuLeLessThanOrderByRecuLeDesc(debut, fin)
                .stream().map(AppelResponse::depuis).toList();
    }
}
