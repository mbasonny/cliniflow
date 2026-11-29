package com.cliniflow;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Test d'intégration de bout en bout côté serveur : vrai PostgreSQL dans Docker (Testcontainers),
 * vraies migrations Flyway, vraie sécurité Spring. Seul le jeton est simulé.
 * Le conteneur est démarré une fois pour toute la classe et partagé par le contexte Spring.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiCliniflowIT {

    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    static {
        POSTGRES.start();
    }

    @Autowired
    private MockMvc mvc;

    private static JwtRequestPostProcessor utilisateur(String nom, String role) {
        return jwt().jwt(j -> j.claim("preferred_username", nom))
                .authorities(new SimpleGrantedAuthority("ROLE_" + role));
    }

    private static JwtRequestPostProcessor patient(long dossier) {
        return jwt().jwt(j -> j.claim("preferred_username", "patient.demo").claim("patient_id", dossier))
                .authorities(new SimpleGrantedAuthority("ROLE_PATIENT"));
    }

    @Test
    void lAccueilCreeUnPatientPuisLeRetrouve() throws Exception {
        String corps = """
                {"nom":"Lavoie","prenom":"Sophie","dateNaissance":"1978-06-21",
                 "numeroAssuranceMaladie":"LAVS78562119","courriel":"sophie@example.com",
                 "telephone":"581-555-0123","languePreferee":"FR"}
                """;

        mvc.perform(post("/api/patients").with(utilisateur("accueil.demo", "ACCUEIL"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.numeroAssuranceMaladieMasque").value("LAVS ****2119"));

        mvc.perform(get("/api/patients").param("recherche", "lavoie").with(utilisateur("accueil.demo", "ACCUEIL")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].prenom").value("Sophie"));
    }

    @Test
    void unDoublonEstRefuseAvecUnProblemDetail() throws Exception {
        String corps = """
                {"nom":"Tremblay","prenom":"Julie","dateNaissance":"1985-04-12",
                 "numeroAssuranceMaladie":"TREJ85541218"}
                """;

        mvc.perform(post("/api/patients").with(utilisateur("accueil.demo", "ACCUEIL"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("patient-doublon"))
                .andExpect(jsonPath("$.title").value("Règle métier non respectée"));
    }

    @Test
    void lesChampsInvalidesSontDetailles() throws Exception {
        mvc.perform(post("/api/patients").with(utilisateur("accueil.demo", "ACCUEIL"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nom\":\"\",\"prenom\":\"A\",\"dateNaissance\":\"2999-01-01\",\"numeroAssuranceMaladie\":\"123\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.champs.nom").exists())
                .andExpect(jsonPath("$.champs.numeroAssuranceMaladie").exists())
                .andExpect(jsonPath("$.champs.dateNaissance").exists());
    }

    @Test
    void lesReglesDAccesSontAppliquees() throws Exception {
        mvc.perform(get("/api/patients")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/patients").with(patient(1))).andExpect(status().isForbidden());
        mvc.perform(post("/api/triage/evaluation").with(utilisateur("accueil.demo", "ACCUEIL"))
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void unPatientNeVoitQueSesPropresRendezVous() throws Exception {
        mvc.perform(get("/api/rendez-vous").with(patient(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].patientId", hasItem(1)))
                .andExpect(jsonPath("$", hasSize(1)));

        mvc.perform(get("/api/rendez-vous").param("patientId", "2").with(patient(1)))
                .andExpect(status().isForbidden());
    }

    @Test
    void unAppelEstConsigneEtApparaitDansLeRapport() throws Exception {
        String appel = """
                {"patientId":1,"nomAppelant":"Julie Tremblay","telephoneAppelant":"514-555-0101",
                 "motif":"Difficulté à respirer",
                 "evaluation":{"age":34,"frequenceCardiaque":128,"saturationOxygene":91,
                               "temperature":39.4,"douleur":7,"etatConscience":"ALERTE"}}
                """;

        mvc.perform(post("/api/appels").with(utilisateur("infirmier.demo", "INFIRMIER"))
                        .contentType(MediaType.APPLICATION_JSON).content(appel))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.niveau").value(2))
                .andExpect(jsonPath("$.orientation").value("URGENCE"))
                .andExpect(jsonPath("$.infirmiere").value("infirmier.demo"));

        String aujourdhui = LocalDate.now(ZoneId.of("America/Toronto")).toString();
        mvc.perform(get("/api/rapports/appels-par-niveau").param("debut", aujourdhui).param("fin", aujourdhui)
                        .with(utilisateur("medecin.demo", "MEDECIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.niveau == 2)].nombre", hasItem(1)));
    }

    @Test
    void unMedecinLitUnPatientAuFormatFhir() throws Exception {
        mvc.perform(get("/fhir/Patient/1").accept("application/fhir+json")
                        .with(utilisateur("medecin.demo", "MEDECIN")))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("application/fhir+json"))
                .andExpect(jsonPath("$.resourceType").value("Patient"))
                .andExpect(jsonPath("$.name[0].family").value("Tremblay"));
    }

    @Test
    void laSondeDeSanteEstPublique() throws Exception {
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
    }
}
