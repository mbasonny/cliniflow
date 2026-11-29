package com.cliniflow.notifications;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Implémentation en mémoire, bornée (les plus anciens identifiants sont retirés).
 * Suffisante pour une seule réplique ; avec plusieurs répliques, on utiliserait Redis (SET NX avec expiration)
 * ou une table avec contrainte d'unicité, partagée par toutes les instances.
 */
@Component
public class RegistreIdempotenceMemoire implements RegistreIdempotence {

    private final Map<UUID, Boolean> identifiants;

    public RegistreIdempotenceMemoire(@Value("${cliniflow.notifications.taille-registre:10000}") int tailleMaximale) {
        this.identifiants = new LinkedHashMap<>(16, 0.75f, false) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<UUID, Boolean> plusAncien) {
                return size() > tailleMaximale;
            }
        };
    }

    @Override
    public synchronized boolean dejaTraite(UUID evenementId) {
        return identifiants.containsKey(evenementId);
    }

    @Override
    public synchronized void marquerTraite(UUID evenementId) {
        identifiants.put(evenementId, Boolean.TRUE);
    }

    synchronized int taille() {
        return identifiants.size();
    }
}
