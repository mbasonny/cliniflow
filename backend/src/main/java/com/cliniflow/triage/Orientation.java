package com.cliniflow.triage;

/** Recommandation donnée à l'appelant à la fin d'une consultation téléphonique. */
public enum Orientation {
    APPEL_911,
    URGENCE,
    CONSULTATION_24_48H,
    AUTOSOINS
}
