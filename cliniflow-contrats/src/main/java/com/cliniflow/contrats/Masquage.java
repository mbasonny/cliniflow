package com.cliniflow.contrats;

/**
 * Masque les coordonnées avant de les écrire dans un journal ou un sujet Kafka (Loi 25, principe de minimisation).
 */
public final class Masquage {

    private Masquage() {
    }

    /** julie.tremblay@example.com devient j***@example.com. */
    public static String courriel(String courriel) {
        if (courriel == null || courriel.isBlank()) {
            return null;
        }
        int arobase = courriel.indexOf('@');
        if (arobase <= 0) {
            return "***";
        }
        return courriel.charAt(0) + "***" + courriel.substring(arobase);
    }

    /** 514-555-0101 devient ***-***-0101 : seuls les quatre derniers chiffres restent visibles. */
    public static String telephone(String telephone) {
        if (telephone == null || telephone.isBlank()) {
            return null;
        }
        String chiffres = telephone.replaceAll("\\D", "");
        if (chiffres.length() < 4) {
            return "***";
        }
        return "***-***-" + chiffres.substring(chiffres.length() - 4);
    }
}
