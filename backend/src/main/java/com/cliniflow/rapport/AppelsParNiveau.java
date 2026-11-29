package com.cliniflow.rapport;

/** Une ligne du rapport. dureeMoyenne est nulle quand un niveau ne compte qu'un appel. */
public record AppelsParNiveau(int niveau, long nombre, double pourcentage, Double dureeMoyenneEntreAppelsMinutes) {
}
