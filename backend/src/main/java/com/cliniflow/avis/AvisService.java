package com.cliniflow.avis;

import com.cliniflow.contrats.NotificationEnvoyee;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AvisService {

    private static final Logger log = LoggerFactory.getLogger(AvisService.class);

    private final AvisRepository repository;

    public AvisService(AvisRepository repository) {
        this.repository = repository;
    }

    /**
     * Enregistre un compte rendu d'envoi. Idempotent : un message Kafka relu (livraison « au moins une fois »)
     * ne crée pas de doublon. REQUIRES_NEW, car l'appel peut venir d'un écouteur AFTER_COMMIT,
     * où la transaction d'origine est déjà terminée.
     *
     * @return true si l'avis a été ajouté, false s'il était déjà connu
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean enregistrer(NotificationEnvoyee notification) {
        return ajouter(notification);
    }

    /**
     * Même règle, dans la transaction courante : utilisé quand le rendez-vous vient d'être créé
     * dans cette même transaction (données de démonstration), sinon la clé étrangère serait invisible.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public boolean enregistrerDansTransaction(NotificationEnvoyee notification) {
        return ajouter(notification);
    }

    private boolean ajouter(NotificationEnvoyee notification) {
        if (repository.existsByEvenementIdAndCanal(notification.evenementId(), notification.canal())) {
            log.info("Avis {} / {} déjà enregistré, ignoré", notification.evenementId(), notification.canal());
            return false;
        }
        repository.save(AvisPatient.depuis(notification));
        return true;
    }

    public List<AvisResponse> lister(Long rendezVousId) {
        var avis = rendezVousId == null
                ? repository.findTop100ByOrderByTraiteLeDesc()
                : repository.findByRendezVousIdOrderByTraiteLeDesc(rendezVousId);
        return avis.stream().map(AvisResponse::depuis).toList();
    }
}
