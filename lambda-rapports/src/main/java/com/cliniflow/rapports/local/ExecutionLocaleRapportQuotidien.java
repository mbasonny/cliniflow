package com.cliniflow.rapports.local;

import com.cliniflow.rapports.ExportInvalideException;
import com.cliniflow.rapports.GenererRapportHandler;
import com.cliniflow.rapports.ValiderExportHandler;
import com.cliniflow.rapports.stockage.StockageObjets;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Exécute localement le même enchaînement que la machine à états statemachine/rapport_quotidien.asl.json,
 * avec les vraies classes Lambda. Sert à la démonstration hors ligne (aucun compte AWS requis)
 * et aux tests du flux complet : ValiderExport → VerifierNombre → GenererRapport | AucunRendezVous | EchecValidation.
 */
public class ExecutionLocaleRapportQuotidien {

    public enum Statut { SUCCES, AUCUN_RENDEZ_VOUS, ECHEC }

    public record Etape(String nom, String type, String detail) {
    }

    public record Resultat(Statut statut, List<Etape> etapes, Map<String, Object> sortie, String erreur) {
    }

    private final ValiderExportHandler valider;
    private final GenererRapportHandler generer;

    public ExecutionLocaleRapportQuotidien(StockageObjets stockage, Clock horloge) {
        this.valider = new ValiderExportHandler(stockage, "");
        this.generer = new GenererRapportHandler(stockage, horloge);
    }

    public Resultat executer(String bucket, String cle) {
        List<Etape> etapes = new ArrayList<>();
        etapes.add(new Etape("EntreeFournie", "Choice", "bucket et cle fournis"));

        Map<String, Object> validation;
        try {
            validation = valider.handleRequest(Map.of("bucket", bucket, "cle", cle), null);
            etapes.add(new Etape("ValiderExport", "Task", validation.get("nombre") + " rendez-vous valides"));
        } catch (ExportInvalideException e) {
            etapes.add(new Etape("ValiderExport", "Task", "ExportInvalideException"));
            etapes.add(new Etape("EchecValidation", "Fail", e.getMessage()));
            return new Resultat(Statut.ECHEC, List.copyOf(etapes), Map.of(), e.getMessage());
        }

        int nombre = ((Number) validation.get("nombre")).intValue();
        etapes.add(new Etape("VerifierNombre", "Choice", "nombre = " + nombre));
        if (nombre == 0) {
            etapes.add(new Etape("AucunRendezVous", "Succeed", "export vide : aucun rapport produit"));
            return new Resultat(Statut.AUCUN_RENDEZ_VOUS, List.copyOf(etapes), validation, null);
        }

        Map<String, Object> sortie = generer.handleRequest(validation, null);
        etapes.add(new Etape("GenererRapport", "Task", sortie.get("cleJson") + ", " + sortie.get("cleCsv")));
        return new Resultat(Statut.SUCCES, List.copyOf(etapes), sortie, null);
    }
}
