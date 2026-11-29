package com.cliniflow.rapports;

/**
 * Export absent, illisible ou non conforme au contrat d'API.
 * Step Functions reçoit le nom de cette classe comme nom d'erreur : l'état Catch de la machine à états
 * la reconnaît et termine l'exécution par l'état EchecValidation, sans nouvelle tentative inutile.
 */
public class ExportInvalideException extends RuntimeException {

    public ExportInvalideException(String message) {
        super(message);
    }

    public ExportInvalideException(String message, Throwable cause) {
        super(message, cause);
    }
}
