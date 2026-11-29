package com.cliniflow.rendezvous;

import com.cliniflow.appel.AppelRepository;
import com.cliniflow.clinique.ProprietesClinique;
import com.cliniflow.commun.RegleMetierException;
import com.cliniflow.commun.RessourceIntrouvableException;
import com.cliniflow.patient.Patient;
import com.cliniflow.patient.PatientService;
import com.cliniflow.rendezvous.dto.Disponibilite;
import com.cliniflow.rendezvous.dto.RendezVousRequest;
import com.cliniflow.rendezvous.dto.RendezVousResponse;
import com.cliniflow.rendezvous.validation.DemandeRendezVous;
import com.cliniflow.rendezvous.validation.RegleRendezVous;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class RendezVousService {

    static final int DUREE_PLAGE_MINUTES = 30;

    private final RendezVousRepository repository;
    private final PatientService patientService;
    private final AppelRepository appels;
    private final RegleRendezVous chaineValidation;
    private final ApplicationEventPublisher evenements;
    private final ProprietesClinique clinique;
    private final Clock horloge;

    public RendezVousService(RendezVousRepository repository, PatientService patientService, AppelRepository appels,
                             RegleRendezVous chaineValidation, ApplicationEventPublisher evenements,
                             ProprietesClinique clinique, Clock horloge) {
        this.repository = repository;
        this.patientService = patientService;
        this.appels = appels;
        this.chaineValidation = chaineValidation;
        this.evenements = evenements;
        this.clinique = clinique;
        this.horloge = horloge;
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

    /** Prochains rendez-vous actifs, toutes journées confondues. */
    public List<RendezVousResponse> prochains() {
        return repository.findTop6ByFinGreaterThanAndStatutInOrderByDebut(LocalDateTime.now(horloge),
                        List.of(StatutRendezVous.PLANIFIE, StatutRendezVous.CONFIRME))
                .stream().map(RendezVousResponse::depuis).toList();
    }

    @Transactional
    public RendezVousResponse planifier(RendezVousRequest requete) {
        Patient patient = patientService.trouver(requete.patientId());
        LocalDateTime fin = requete.debut().plusMinutes(requete.dureeMinutes());

        chaineValidation.valider(new DemandeRendezVous(patient.getId(), requete.debut(), fin, requete.professionnel()));

        RendezVous rdv = new RendezVous(patient, requete.debut(), fin, requete.motif(), requete.professionnel());
        if (requete.appelId() != null) {
            var appel = appels.findById(requete.appelId())
                    .orElseThrow(() -> new RessourceIntrouvableException("Appel", requete.appelId()));
            if (appel.getPatient() != null && !appel.getPatient().getId().equals(patient.getId())) {
                throw new RegleMetierException("appel-autre-patient", "Cet appel concerne un autre patient.");
            }
            rdv.rattacherAuTriage(appel.getId(), appel.getNiveau());
        }
        return RendezVousResponse.depuis(repository.save(rdv));
    }

    /**
     * Patron Observateur : le service annonce « un rendez-vous est confirmé » sans savoir qui écoute.
     * Selon la configuration, l'abonné publie vers Kafka ou enregistre l'avis dans le bac à sable local.
     */
    @Transactional
    public RendezVousResponse confirmer(Long id) {
        RendezVous rdv = trouver(id);
        rdv.confirmer();
        evenements.publishEvent(EvenementsRendezVous.confirme(rdv, horloge));
        return RendezVousResponse.depuis(rdv);
    }

    @Transactional
    public RendezVousResponse completer(Long id) {
        RendezVous rdv = trouver(id);
        rdv.completer();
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

    /** Plages libres de 30 minutes pour une journée, tous professionnels ou un seul. */
    public List<Disponibilite> disponibilites(LocalDate jour, String professionnel) {
        if (jour.getDayOfWeek() == DayOfWeek.SATURDAY || jour.getDayOfWeek() == DayOfWeek.SUNDAY) {
            return List.of();
        }
        List<RendezVous> occupes = repository.findByDebutGreaterThanEqualAndDebutLessThanOrderByDebut(
                        jour.atStartOfDay(), jour.plusDays(1).atStartOfDay()).stream()
                .filter(r -> r.getStatut() != StatutRendezVous.ANNULE)
                .toList();
        List<String> pros = professionnel == null || professionnel.isBlank()
                ? clinique.professionnels() : List.of(professionnel);
        LocalDateTime maintenant = LocalDateTime.now(horloge);

        List<Disponibilite> libres = new ArrayList<>();
        for (String pro : pros) {
            LocalDateTime debut = jour.atTime(clinique.heureOuverture());
            LocalDateTime limite = jour.atTime(clinique.heureFermeture());
            while (!debut.plusMinutes(DUREE_PLAGE_MINUTES).isAfter(limite)) {
                LocalDateTime fin = debut.plusMinutes(DUREE_PLAGE_MINUTES);
                LocalDateTime d = debut;
                boolean pris = occupes.stream().anyMatch(r -> r.getProfessionnel().equals(pro)
                        && r.getDebut().isBefore(fin) && r.getFin().isAfter(d));
                if (!pris && debut.isAfter(maintenant)) {
                    libres.add(new Disponibilite(pro, debut, fin));
                }
                debut = fin;
            }
        }
        return libres;
    }

    private RendezVous trouver(Long id) {
        return repository.findById(id).orElseThrow(() -> new RessourceIntrouvableException("Rendez-vous", id));
    }
}
