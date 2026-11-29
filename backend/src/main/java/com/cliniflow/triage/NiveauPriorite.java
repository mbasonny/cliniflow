package com.cliniflow.triage;

/**
 * Cinq niveaux inspirés de l'Échelle canadienne de triage et de gravité (ÉTG).
 * Le délai est le temps maximal visé avant l'évaluation par un médecin.
 * Ces seuils servent la démonstration et ne constituent pas un outil clinique.
 */
public enum NiveauPriorite {
    REANIMATION(1, "Réanimation", 0, Orientation.APPEL_911),
    TRES_URGENT(2, "Très urgent", 15, Orientation.URGENCE),
    URGENT(3, "Urgent", 30, Orientation.URGENCE),
    MOINS_URGENT(4, "Moins urgent", 60, Orientation.CONSULTATION_24_48H),
    NON_URGENT(5, "Non urgent", 120, Orientation.AUTOSOINS);

    private final int niveau;
    private final String libelle;
    private final int delaiMaximalMinutes;
    private final Orientation orientation;

    NiveauPriorite(int niveau, String libelle, int delaiMaximalMinutes, Orientation orientation) {
        this.niveau = niveau;
        this.libelle = libelle;
        this.delaiMaximalMinutes = delaiMaximalMinutes;
        this.orientation = orientation;
    }

    public static NiveauPriorite deNiveau(int niveau) {
        for (NiveauPriorite n : values()) {
            if (n.niveau == niveau) {
                return n;
            }
        }
        throw new IllegalArgumentException("Niveau inconnu : " + niveau);
    }

    /** Le plus urgent des deux (le plus petit numéro). */
    public NiveauPriorite plusUrgentQue(NiveauPriorite autre) {
        return this.niveau <= autre.niveau ? this : autre;
    }

    public int niveau() {
        return niveau;
    }

    public String libelle() {
        return libelle;
    }

    public int delaiMaximalMinutes() {
        return delaiMaximalMinutes;
    }

    public Orientation orientation() {
        return orientation;
    }
}
