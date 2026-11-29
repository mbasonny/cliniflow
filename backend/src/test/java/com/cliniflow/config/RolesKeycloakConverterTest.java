package com.cliniflow.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

class RolesKeycloakConverterTest {

    private final RolesKeycloakConverter convertisseur = new RolesKeycloakConverter();

    private static Jwt jeton(Map<String, Object> claims) {
        return new Jwt("valeur", Instant.now(), Instant.now().plusSeconds(300), Map.of("alg", "RS256"), claims);
    }

    @Test
    void transformeLesRolesDuRoyaumeEnAutorites() {
        Jwt jwt = jeton(Map.of("sub", "1", "realm_access", Map.of("roles", List.of("INFIRMIER", "offline_access"))));

        assertThat(convertisseur.convert(jwt))
                .extracting(GrantedAuthority::getAuthority)
                .containsExactlyInAnyOrder("ROLE_INFIRMIER", "ROLE_offline_access");
    }

    @Test
    void jetonSansRoleDonneAucuneAutorite() {
        assertThat(convertisseur.convert(jeton(Map.of("sub", "1")))).isEmpty();
    }
}
