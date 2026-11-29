package com.cliniflow.commun;

import java.net.URI;
import java.util.Map;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Traduit les exceptions en réponses ProblemDetail (RFC 9457).
 * Les clients reçoivent toujours le même format d'erreur, et aucune trace technique ne sort de l'API.
 */
@RestControllerAdvice
public class GestionnaireErreurs {

    private static final Logger log = LoggerFactory.getLogger(GestionnaireErreurs.class);
    private static final String BASE_TYPE = "https://cliniflow.dev/erreurs/";

    @ExceptionHandler(RessourceIntrouvableException.class)
    ProblemDetail introuvable(RessourceIntrouvableException e) {
        return probleme(HttpStatus.NOT_FOUND, "ressource-introuvable", "Ressource introuvable", e.getMessage());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    ProblemDetail routeInconnue(NoResourceFoundException e) {
        return probleme(HttpStatus.NOT_FOUND, "ressource-introuvable", "Ressource introuvable",
                "Aucune ressource à cette adresse.");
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

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            MissingServletRequestParameterException.class, MultipartException.class})
    ProblemDetail requeteIllisible(Exception e) {
        return probleme(HttpStatus.BAD_REQUEST, "requete-illisible", "Requête illisible",
                "Le corps ou les paramètres de la requête sont mal formés.");
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    ProblemDetail fichierTropGros(MaxUploadSizeExceededException e) {
        return probleme(HttpStatus.PAYLOAD_TOO_LARGE, "fichier-trop-gros", "Fichier trop volumineux",
                "Le fichier dépasse la taille autorisée.");
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail conflit(DataIntegrityViolationException e) {
        return probleme(HttpStatus.CONFLICT, "conflit", "Conflit de données",
                "La donnée existe déjà ou viole une contrainte d'intégrité.");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ProblemDetail modificationConcurrente(ObjectOptimisticLockingFailureException e) {
        return probleme(HttpStatus.CONFLICT, "modification-concurrente", "Modification concurrente",
                "La donnée a été modifiée par quelqu'un d'autre. Rechargez puis réessayez.");
    }

    @ExceptionHandler(BadCredentialsException.class)
    ProblemDetail identifiantsInvalides(BadCredentialsException e) {
        return probleme(HttpStatus.UNAUTHORIZED, "identifiants-invalides", "Connexion refusée", e.getMessage());
    }

    /** Levée par AccesPatient dans un contrôleur : on la traduit ici, sinon le gestionnaire générique en ferait une 500. */
    @ExceptionHandler(AccessDeniedException.class)
    ProblemDetail accesRefuse(AccessDeniedException e) {
        return probleme(HttpStatus.FORBIDDEN, "acces-refuse", "Accès refusé", e.getMessage());
    }

    @ExceptionHandler(Exception.class)
    ProblemDetail inattendue(Exception e) {
        log.error("Erreur inattendue", e);
        return probleme(HttpStatus.INTERNAL_SERVER_ERROR, "erreur-interne", "Erreur interne",
                "Une erreur inattendue est survenue. L'équipe a été prévenue.");
    }

    private ProblemDetail probleme(HttpStatus statut, String type, String titre, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, detail);
        pd.setType(URI.create(BASE_TYPE + type));
        pd.setTitle(titre);
        return pd;
    }
}
