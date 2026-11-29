package com.cliniflow.rapports.stockage;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** Stockage en mémoire, utilisé par les tests et par la simulation locale de l'API. */
public class StockageMemoire implements StockageObjets {

    private final Map<String, byte[]> objets = new ConcurrentHashMap<>();

    @Override
    public Optional<byte[]> lire(String bucket, String cle) {
        return Optional.ofNullable(objets.get(bucket + "/" + cle));
    }

    @Override
    public void ecrire(String bucket, String cle, byte[] contenu, String typeContenu) {
        objets.put(bucket + "/" + cle, contenu.clone());
    }
}
