package com.cliniflow.commun;

/** Levée quand une ressource demandée n'existe pas. Traduite en HTTP 404. */
public class RessourceIntrouvableException extends RuntimeException {

    public RessourceIntrouvableException(String ressource, Object id) {
        super(ressource + " introuvable : " + id);
    }
}
