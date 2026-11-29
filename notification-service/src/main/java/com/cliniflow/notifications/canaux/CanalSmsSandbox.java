package com.cliniflow.notifications.canaux;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.Masquage;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * SMS BAC À SABLE : journalise l'envoi sans rien transmettre.
 * En production, cette classe appellerait l'API du fournisseur après avoir normalisé le numéro en E.164 (+15145550101).
 */
@Component
public class CanalSmsSandbox implements CanalNotification {

    static final String FOURNISSEUR = "sandbox-sms";
    private static final Logger log = LoggerFactory.getLogger(CanalSmsSandbox.class);

    @Override
    public Canal type() {
        return Canal.SMS;
    }

    @Override
    public ResultatEnvoi envoyer(MessageNotification message) {
        String chiffres = message.destinataire().replaceAll("\\D", "");
        if (chiffres.length() < 10) {
            return ResultatEnvoi.echec(type(), FOURNISSEUR, "Numéro de téléphone invalide");
        }
        String identifiant = "sandbox-sms-" + UUID.randomUUID();
        log.info("[SANDBOX] SMS simulé vers {} ({} caractères), réf. {}",
                Masquage.telephone(message.destinataire()), message.corps().length(), message.referenceInterne());
        return ResultatEnvoi.envoye(type(), FOURNISSEUR, identifiant);
    }
}
