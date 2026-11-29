package com.cliniflow.rapports.stockage;

import java.util.Optional;

/**
 * Port de stockage d'objets (architecture hexagonale) : S3 en production, mémoire en local et en test.
 * Les fonctions Lambda ne connaissent que cette interface.
 */
public interface StockageObjets {

    Optional<byte[]> lire(String bucket, String cle);

    void ecrire(String bucket, String cle, byte[] contenu, String typeContenu);
}
