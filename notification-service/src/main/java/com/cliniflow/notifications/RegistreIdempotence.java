package com.cliniflow.notifications;

import java.util.UUID;

/**
 * Registre des événements déjà traités. Kafka garantit une livraison « au moins une fois » :
 * après un rééquilibrage du groupe ou un redémarrage, le même événement peut être relu.
 * Sans ce registre, le patient recevrait deux fois la même confirmation.
 */
public interface RegistreIdempotence {

    boolean dejaTraite(UUID evenementId);

    void marquerTraite(UUID evenementId);
}
