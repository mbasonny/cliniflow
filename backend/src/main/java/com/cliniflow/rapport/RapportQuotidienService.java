package com.cliniflow.rapport;

import com.cliniflow.rapports.local.ExecutionLocaleRapportQuotidien;
import com.cliniflow.rapports.local.ExecutionLocaleRapportQuotidien.Etape;
import com.cliniflow.rapports.stockage.StockageMemoire;
import com.cliniflow.rendezvous.RendezVousService;
import com.cliniflow.rendezvous.dto.RendezVousResponse;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Rapport quotidien « serverless », exécuté localement.
 * En production : l'API dépose l'export dans S3, EventBridge démarre la machine à états Step Functions,
 * et les deux Lambda Java (module lambda-rapports) produisent le rapport. Ici, le même code Lambda est
 * exécuté dans le processus de l'API, avec un stockage en mémoire à la place de S3 : la démonstration
 * fonctionne sans compte AWS, et le résultat est identique.
 */
@Service
public class RapportQuotidienService {

    static final String BUCKET_LOCAL = "cliniflow-rapports-local";

    private final RendezVousService rendezVous;
    private final ObjectMapper json;
    private final Clock horloge;

    public RapportQuotidienService(RendezVousService rendezVous, ObjectMapper json, Clock horloge) {
        this.rendezVous = rendezVous;
        this.json = json;
        this.horloge = horloge;
    }

    public record ResultatRapport(String statut, String cleExport, List<Etape> etapes, JsonNode rapport,
                                  String csv, String erreur) {
    }

    public List<RendezVousResponse> export(LocalDate jour) {
        return rendezVous.listerDuJour(jour);
    }

    public ResultatRapport executer(LocalDate jour) {
        StockageMemoire stockage = new StockageMemoire();
        String cle = "exports/" + jour + ".json";
        stockage.ecrire(BUCKET_LOCAL, cle, serialiser(export(jour)), "application/json");

        var resultat = new ExecutionLocaleRapportQuotidien(stockage, horloge).executer(BUCKET_LOCAL, cle);

        JsonNode rapport = stockage.lire(BUCKET_LOCAL, "rapports/" + jour + ".json").map(this::lire).orElse(null);
        String csv = stockage.lire(BUCKET_LOCAL, "rapports/" + jour + ".csv")
                .map(b -> new String(b, StandardCharsets.UTF_8).replace("﻿", ""))
                .orElse(null);
        return new ResultatRapport(resultat.statut().name(), cle, resultat.etapes(), rapport, csv, resultat.erreur());
    }

    private byte[] serialiser(Object valeur) {
        try {
            return json.writeValueAsBytes(valeur);
        } catch (JsonProcessingException e) {
            throw new UncheckedIOException(e);
        }
    }

    private JsonNode lire(byte[] contenu) {
        try {
            return json.readTree(contenu);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
