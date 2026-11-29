package com.cliniflow.rendezvous;

import com.cliniflow.commun.RessourceIntrouvableException;
import com.cliniflow.patient.Patient;
import com.cliniflow.patient.PatientService;
import com.cliniflow.rendezvous.dto.RendezVousRequest;
import com.cliniflow.rendezvous.dto.RendezVousResponse;
import com.cliniflow.rendezvous.validation.DemandeRendezVous;
import com.cliniflow.rendezvous.validation.RegleRendezVous;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RendezVousService {

    private final RendezVousRepository repository;
    private final PatientService patientService;
    private final RegleRendezVous chaineValidation;
    private final ApplicationEventPublisher evenements;

    public RendezVousService(RendezVousRepository repository, PatientService patientService,
                             RegleRendezVous chaineValidation, ApplicationEventPublisher evenements) {
        this.repository = repository;
        this.patientService = patientService;
        this.chaineValidation = chaineValidation;
        this.evenements = evenements;
    }

    public List<RendezVousResponse> listerDuJour(LocalDate jour) {
        // Intervalle semi-ouvert [minuit, minuit du lendemain) : un rendez-vous à minuit pile
        // appartient au lendemain, pas aux deux journées comme avec Between.
        return repository.findByDebutGreaterThanEqualAndDebutLessThanOrderByDebut(
                        jour.atStartOfDay(), jour.plusDays(1).atStartOfDay())
                .stream().map(RendezVousResponse::depuis).toList();
    }

    public List<RendezVousResponse> listerPourPatient(Long patientId) {
        return repository.findByPatientIdOrderByDebutDesc(patientId)
                .stream().map(RendezVousResponse::depuis).toList();
    }

    @Transactional
    public RendezVousResponse planifier(RendezVousRequest requete) {
        Patient patient = patientService.trouver(requete.patientId());
        LocalDateTime fin = requete.debut().plusMinutes(requete.dureeMinutes());

        chaineValidation.valider(new DemandeRendezVous(patient.getId(), requete.debut(), fin, requete.professionnel()));

        RendezVous rdv = new RendezVous(patient, requete.debut(), fin, requete.motif(), requete.professionnel());
        return RendezVousResponse.depuis(repository.save(rdv));
    }

    /**
     * Patron Observateur : le service annonce « un rendez-vous est confirmé »
     * sans savoir qui écoute. L'envoi vers Kafka est un abonné parmi d'autres ;
     * on pourrait en ajouter un pour l'audit sans toucher à cette méthode.
     */
    @Transactional
    public RendezVousResponse confirmer(Long id) {
        RendezVous rdv = trouver(id);
        rdv.confirmer();
        evenements.publishEvent(RendezVousConfirmeEvent.depuis(rdv));
        return RendezVousResponse.depuis(rdv);
    }

    /**
     * @param restreintAuPatient null pour le personnel; sinon le dossier du patient connecté,
     *                           qui ne peut annuler que ses propres rendez-vous.
     */
    @Transactional
    public RendezVousResponse annuler(Long id, Long restreintAuPatient) {
        RendezVous rdv = trouver(id);
        if (restreintAuPatient != null && !restreintAuPatient.equals(rdv.getPatient().getId())) {
            // 404 plutôt que 403 : on ne confirme pas l'existence du rendez-vous d'un autre patient.
            throw new RessourceIntrouvableException("Rendez-vous", id);
        }
        rdv.annuler();
        return RendezVousResponse.depuis(rdv);
    }

    private RendezVous trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Rendez-vous", id));
    }
}
