package com.cliniflow.appel;

import com.cliniflow.appel.dto.AppelRequest;
import com.cliniflow.appel.dto.AppelResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/appels")
@Tag(name = "Consultation téléphonique", description = "Consignation des appels et orientation")
public class AppelController {

    private final AppelService service;
    private final Clock horloge;

    public AppelController(AppelService service, Clock horloge) {
        this.service = service;
        this.horloge = horloge;
    }

    /**
     * L'identité de l'infirmière vient du jeton, jamais du corps de la requête :
     * un client ne doit pas pouvoir signer un acte au nom de quelqu'un d'autre.
     */
    @PostMapping
    @Operation(summary = "Consigner un appel et calculer l'orientation")
    public ResponseEntity<AppelResponse> consigner(@Valid @RequestBody AppelRequest requete,
                                                   @AuthenticationPrincipal Jwt jeton) {
        AppelResponse cree = service.consigner(requete, jeton.getClaimAsString("preferred_username"));
        return ResponseEntity.created(URI.create("/api/appels/" + cree.id())).body(cree);
    }

    @GetMapping
    @Operation(summary = "Lister les appels d'une journée")
    public List<AppelResponse> lister(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        // La journée par défaut est celle de la clinique, pas celle du fuseau du serveur (souvent UTC).
        return service.listerDuJour(date != null ? date : LocalDate.now(horloge));
    }
}
