package com.cliniflow.notifications.canaux;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.Masquage;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Courriel BAC À SABLE : journalise l'envoi sans rien transmettre.
 * Les adresses du domaine réservé « invalid.example » sont refusées, ce qui permet de démontrer le chemin d'échec.
 */
@Component
public class CanalCourrielSandbox implements CanalNotification {

    static final String FOURNISSEUR = "sandbox-courriel";
    private static final Logger log = LoggerFactory.getLogger(CanalCourrielSandbox.class);

    @Override
    public Canal type() {
        return Canal.COURRIEL;
    }

    @Override
    public ResultatEnvoi envoyer(MessageNotification message) {
        if (message.destinataire().toLowerCase().endsWith("@invalid.example")) {
            log.warn("Courriel refusé par le bac à sable pour {}", Masquage.courriel(message.destinataire()));
            return ResultatEnvoi.echec(type(), FOURNISSEUR, "Adresse refusée par le fournisseur (bac à sable)");
        }
        String identifiant = "sandbox-courriel-" + UUID.randomUUID();
        log.info("[SANDBOX] Courriel simulé vers {} ({} caractères), réf. {}",
                Masquage.courriel(message.destinataire()), message.corps().length(), message.referenceInterne());
        return ResultatEnvoi.envoye(type(), FOURNISSEUR, identifiant);
    }
}
