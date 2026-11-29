package com.cliniflow.config;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

/**
 * Règles d'accès par rôle (RBAC). Le principe du moindre privilège s'applique :
 * chaque rôle reçoit seulement ce dont son travail a besoin, et tout ce qui
 * n'est pas listé exige au minimum d'être authentifié.
 */
@Configuration
public class SecuriteConfig {

    @Bean
    public SecurityFilterChain filtreSecurite(HttpSecurity http) throws Exception {
        http
                // API sans état avec jeton Bearer : pas de cookie de session, donc pas de risque CSRF classique.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // En production, /actuator/prometheus est réservé au réseau interne (NetworkPolicy, pare-feu).
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/patients/**").hasAnyRole("ACCUEIL", "MEDECIN", "INFIRMIER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/patients").hasAnyRole("ACCUEIL", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/rendez-vous/*/confirmation").hasAnyRole("ACCUEIL", "MEDECIN", "ADMIN")
                        .requestMatchers("/api/rendez-vous/**").hasAnyRole("ACCUEIL", "MEDECIN", "ADMIN", "PATIENT")
                        .requestMatchers("/api/triage/**", "/api/appels/**").hasAnyRole("INFIRMIER", "MEDECIN")
                        .requestMatchers("/api/rapports/**").hasAnyRole("ADMIN", "MEDECIN")
                        .requestMatchers("/api/migration/**").hasRole("ADMIN")
                        .requestMatchers("/fhir/**").hasAnyRole("MEDECIN", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurJwt())));
        return http.build();
    }

    private JwtAuthenticationConverter convertisseurJwt() {
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(new RolesKeycloakConverter());
        convertisseur.setPrincipalClaimName("preferred_username");
        return convertisseur;
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${cliniflow.cors.origines-autorisees}") List<String> origines) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origines);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
