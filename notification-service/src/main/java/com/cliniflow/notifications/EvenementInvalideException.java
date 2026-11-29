package com.cliniflow.notifications;

/** Message qui ne respecte pas le contrat : inutile de réessayer, il part directement au sujet de rejet. */
public class EvenementInvalideException extends RuntimeException {

    public EvenementInvalideException(String message) {
        super(message);
    }
}
