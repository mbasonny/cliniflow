package com.cliniflow.notifications.canaux;

import com.cliniflow.contrats.Canal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** Patron Fabrique : retrouve l'implémentation d'un canal. Ajouter un canal = ajouter un @Component. */
@Component
public class FabriqueCanaux {

    private final Map<Canal, CanalNotification> canaux = new EnumMap<>(Canal.class);

    public FabriqueCanaux(List<CanalNotification> implementations) {
        implementations.forEach(c -> canaux.put(c.type(), c));
    }

    public CanalNotification canal(Canal type) {
        CanalNotification canal = canaux.get(type);
        if (canal == null) {
            throw new IllegalStateException("Aucun canal configuré pour " + type);
        }
        return canal;
    }
}
