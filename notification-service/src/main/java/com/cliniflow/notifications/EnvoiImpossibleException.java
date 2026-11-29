package com.cliniflow.notifications;

/** Aucun canal n'a pu envoyer l'avis : le message sera retenté, puis mis de côté dans la DLQ. */
public class EnvoiImpossibleException extends RuntimeException {

    public EnvoiImpossibleException(String message) {
        super(message);
    }
}
