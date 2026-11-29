package com.cliniflow.commun;

import java.net.URI;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Traduit les exceptions en réponses ProblemDetail (RFC 9457).
 * Les clients (Angular, React) reçoivent toujours le même format d'erreur,
 * et aucune trace technique ne sort de l'API.
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    private static final String BASE_TYPE = "https://cliniflow.dev/erreurs/";

    @ExceptionHandler(RessourceIntrouvableException.class)
    ProblemDetail introuvable(RessourceIntrouvableException e) {
        return probleme(HttpStatus.NOT_FOUND, "ressource-introuvable", "Ressource introuvable", e.getMessage());
    }

    @ExceptionHandler(RegleMetierException.class)
    ProblemDetail regleMetier(RegleMetierException e) {
        ProblemDetail pd = probleme(HttpStatus.UNPROCESSABLE_ENTITY, e.getCode(), "Règle métier non respectée", e.getMessage());
        pd.setProperty("code", e.getCode());
        return pd;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail validation(MethodArgumentNotValidException e) {
        Map<String, String> champs = e.getBindingResult().getFieldErrors().stream()
                .collect(Collectors.toMap(
                        fe -> fe.getField(),
                        fe -> fe.getDefaultMessage() == null ? "valeur invalide" : fe.getDefaultMessage(),
                        (premier, second) -> premier));
        ProblemDetail pd = probleme(HttpStatus.BAD_REQUEST, "validation", "Données invalides",
                "Un ou plusieurs champs sont invalides.");
        pd.setProperty("champs", champs);
        return pd;
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflit(DataIntegrityViolationException e) {
        return probleme(HttpStatus.CONFLICT, "conflit", "Conflit de données",
                "La donnée existe déjà ou viole une contrainte d'intégrité.");
    }

    private ProblemDetail probleme(HttpStatus statut, String type, String titre, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, detail);
        pd.setType(URI.create(BASE_TYPE + type));
        pd.setTitle(titre);
        return pd;
    }
}
