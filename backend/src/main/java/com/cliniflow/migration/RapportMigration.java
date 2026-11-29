package com.cliniflow.migration;

import java.util.List;

/** Bilan d'une migration : on rend compte de chaque ligne rejetée, jamais d'un échec global muet. */
public record RapportMigration(int lignesLues, int importees, int rejetees, List<ErreurLigne> erreurs) {

    public record ErreurLigne(int ligne, String message) {
    }
}
