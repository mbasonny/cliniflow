package com.cliniflow.notifications.canaux;

import com.cliniflow.contrats.Canal;
import com.cliniflow.contrats.StatutEnvoi;

public record ResultatEnvoi(Canal canal, StatutEnvoi statut, String fournisseur, String identifiantFournisseur,
                            String erreur) {

    public static ResultatEnvoi envoye(Canal canal, String fournisseur, String identifiant) {
        return new ResultatEnvoi(canal, StatutEnvoi.ENVOYE, fournisseur, identifiant, null);
    }

    public static ResultatEnvoi echec(Canal canal, String fournisseur, String erreur) {
        return new ResultatEnvoi(canal, StatutEnvoi.ECHEC, fournisseur, null, erreur);
    }

    public boolean reussi() {
        return statut == StatutEnvoi.ENVOYE;
    }
}
