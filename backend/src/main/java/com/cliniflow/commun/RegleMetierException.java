package com.cliniflow.commun;

/**
 * Levée quand une règle métier est violée (chevauchement, horaire, transition de statut).
 * Traduite en HTTP 422 : la requête est bien formée, mais le métier la refuse.
 */
public class RegleMetierException extends RuntimeException {

    private final String code;

    public RegleMetierException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
