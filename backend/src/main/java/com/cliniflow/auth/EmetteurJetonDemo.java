package com.cliniflow.auth;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/**
 * Émetteur de jetons du mode « demo » : il remplace Keycloak quand on veut lancer CliniFlow seul.
 * Les jetons ont la même forme que ceux de Keycloak (preferred_username, realm_access.roles, patient_id),
 * donc le reste de l'API (règles d'accès, convertisseur de rôles) est strictement identique dans les deux modes.
 * La paire de clés RSA est générée au démarrage et n'est jamais écrite sur disque : redémarrer invalide les jetons.
 */
@Configuration
@ConditionalOnProperty(prefix = "cliniflow.securite", name = "mode", havingValue = "demo", matchIfMissing = true)
public class EmetteurJetonDemo {

    private final RSAKey cle;
    private final NimbusJwtEncoder encodeur;
    private final String emetteur;
    private final Duration duree;
    private final Clock horloge;

    public EmetteurJetonDemo(@Value("${cliniflow.securite.emetteur}") String emetteur,
                             @Value("${cliniflow.securite.duree-jeton}") Duration duree,
                             Clock horloge) throws NoSuchAlgorithmException {
        KeyPairGenerator generateur = KeyPairGenerator.getInstance("RSA");
        generateur.initialize(2048);
        KeyPair paire = generateur.generateKeyPair();
        this.cle = new RSAKey.Builder((RSAPublicKey) paire.getPublic())
                .privateKey((RSAPrivateKey) paire.getPrivate())
                .keyID(UUID.randomUUID().toString())
                .build();
        this.encodeur = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(cle)));
        this.emetteur = emetteur;
        this.duree = duree;
        this.horloge = horloge;
    }

    /** Décodeur utilisé par le serveur de ressources : signature, expiration et émetteur sont vérifiés. */
    @Bean
    public JwtDecoder jwtDecoder() throws Exception {
        NimbusJwtDecoder decodeur = NimbusJwtDecoder.withPublicKey(cle.toRSAPublicKey()).build();
        decodeur.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefaultWithIssuer(emetteur)));
        return decodeur;
    }

    public JetonEmis emettre(CompteDemonstration compte) {
        Instant maintenant = Instant.now(horloge);
        JwtClaimsSet.Builder revendications = JwtClaimsSet.builder()
                .issuer(emetteur)
                .subject(compte.nomUtilisateur())
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(duree))
                .id(UUID.randomUUID().toString())
                .claim("preferred_username", compte.nomUtilisateur())
                .claim("name", compte.nomComplet())
                .claim("realm_access", Map.of("roles", compte.roles()));
        if (compte.patientId() != null) {
            revendications.claim("patient_id", compte.patientId());
        }
        JwsHeader entete = JwsHeader.with(SignatureAlgorithm.RS256).keyId(cle.getKeyID()).build();
        String valeur = encodeur.encode(JwtEncoderParameters.from(entete, revendications.build())).getTokenValue();
        return new JetonEmis(valeur, duree.toSeconds());
    }

    /** Clé publique au format JWKS, pour qu'un autre service puisse vérifier les jetons. */
    public Map<String, Object> jwks() {
        return new JWKSet(cle.toPublicJWK()).toJSONObject();
    }

    public record JetonEmis(String valeur, long expireDansSecondes) {
    }
}
