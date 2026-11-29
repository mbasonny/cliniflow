package com.cliniflow.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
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

    private static final String[] PERSONNEL = {"ADMIN", "MEDECIN", "INFIRMIER", "ACCUEIL"};

    @Bean
    public SecurityFilterChain filtreSecurite(HttpSecurity http, ObjectMapper json) throws Exception {
        http
                // API sans état avec jeton Bearer : pas de cookie de session, donc pas de risque CSRF classique.
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .headers(h -> h.contentSecurityPolicy(c -> c.policyDirectives(
                        "default-src 'self'; img-src 'self' data:; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'")))
                .authorizeHttpRequests(auth -> auth
                        // En production, /actuator/prometheus est réservé au réseau interne (NetworkPolicy, pare-feu).
                        .requestMatchers("/actuator/health/**", "/actuator/info", "/actuator/prometheus").permitAll()
                        .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/jeton").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/comptes", "/api/auth/jwks").permitAll()
                        .requestMatchers("/error").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/patients/**").hasAnyRole(PERSONNEL)
                        .requestMatchers(HttpMethod.POST, "/api/patients").hasAnyRole("ACCUEIL", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/rendez-vous/*/confirmation").hasAnyRole("ACCUEIL", "MEDECIN", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/rendez-vous/*/completion").hasAnyRole("MEDECIN", "INFIRMIER", "ADMIN")
                        .requestMatchers("/api/rendez-vous/**").hasAnyRole("ACCUEIL", "MEDECIN", "INFIRMIER", "ADMIN", "PATIENT")
                        .requestMatchers("/api/triage/**", "/api/appels/**").hasAnyRole("INFIRMIER", "MEDECIN")
                        .requestMatchers("/api/avis/**").hasAnyRole("ACCUEIL", "MEDECIN", "ADMIN")
                        .requestMatchers("/api/tableau-de-bord/**").hasAnyRole(PERSONNEL)
                        .requestMatchers("/api/rapports/**").hasAnyRole("ADMIN", "MEDECIN")
                        .requestMatchers("/api/migration/**").hasRole("ADMIN")
                        .requestMatchers("/fhir/**").hasAnyRole("MEDECIN", "ADMIN")
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(convertisseurJwt()))
                        .authenticationEntryPoint(nonAuthentifie(json))
                        .accessDeniedHandler(accesRefuse(json)))
                .exceptionHandling(e -> e.authenticationEntryPoint(nonAuthentifie(json)).accessDeniedHandler(accesRefuse(json)));
        return http.build();
    }

    private JwtAuthenticationConverter convertisseurJwt() {
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(new RolesKeycloakConverter());
        convertisseur.setPrincipalClaimName("preferred_username");
        return convertisseur;
    }

    /** 401 au format ProblemDetail, comme toutes les autres erreurs de l'API. */
    private static AuthenticationEntryPoint nonAuthentifie(ObjectMapper json) {
        return (requete, reponse, e) -> ecrire(json, reponse, HttpStatus.UNAUTHORIZED,
                "Authentification requise", "Un jeton Bearer valide est requis.");
    }

    private static AccessDeniedHandler accesRefuse(ObjectMapper json) {
        return (requete, reponse, e) -> ecrire(json, reponse, HttpStatus.FORBIDDEN,
                "Accès refusé", "Votre rôle ne permet pas cette action.");
    }

    private static void ecrire(ObjectMapper json, jakarta.servlet.http.HttpServletResponse reponse,
                               HttpStatus statut, String titre, String detail) throws java.io.IOException {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(statut, detail);
        pd.setTitle(titre);
        if (statut == HttpStatus.UNAUTHORIZED) {
            reponse.setHeader("WWW-Authenticate", "Bearer");
        }
        reponse.setStatus(statut.value());
        reponse.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        json.writeValue(reponse.getOutputStream(), pd);
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource(
            @Value("${cliniflow.cors.origines-autorisees}") List<String> origines) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(origines);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        config.setExposedHeaders(List.of("Location"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
