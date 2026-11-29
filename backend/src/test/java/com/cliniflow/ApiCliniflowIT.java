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

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Test d'intégration de bout en bout côté serveur : vrai PostgreSQL dans Docker (Testcontainers),
 * vraies migrations Flyway, vraie sécurité Spring. Seul le jeton est simulé.
 * Le conteneur est démarré une fois pour toute la classe et partagé par le contexte Spring.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiCliniflowIT implements PostgresTestcontainer {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    /** Prochain jour ouvrable à 10 h : toujours dans le futur et dans les heures d'ouverture. */
    private static LocalDateTime prochainCreneau(int heure) {
        LocalDate jour = LocalDate.now(ZoneId.of("America/Toronto")).plusDays(1);
        while (jour.getDayOfWeek() == DayOfWeek.SATURDAY || jour.getDayOfWeek() == DayOfWeek.SUNDAY) {
            jour = jour.plusDays(1);
        }
        return jour.atTime(heure, 0);
    }

    private String connexion(String utilisateur, String motDePasse) throws Exception {
        String reponse = mvc.perform(post("/api/auth/jeton").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomUtilisateur\":\"" + utilisateur + "\",\"motDePasse\":\"" + motDePasse + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return json.readTree(reponse).get("accessToken").asText();
    }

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

    @Test
    void unCompteDeDemonstrationObtientUnJetonSigneQueLApiAccepte() throws Exception {
        String jeton = connexion("medecin.demo", "Demo123!");

        mvc.perform(get("/api/moi").header("Authorization", "Bearer " + jeton))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomUtilisateur").value("medecin.demo"))
                .andExpect(jsonPath("$.roles[0]").value("MEDECIN"));
        mvc.perform(get("/fhir/Patient/2").header("Authorization", "Bearer " + jeton))
                .andExpect(status().isOk());
    }

    @Test
    void unMauvaisMotDePasseEstRefuse() throws Exception {
        mvc.perform(post("/api/auth/jeton").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nomUtilisateur\":\"admin.demo\",\"motDePasse\":\"faux\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Connexion refusée"));
    }

    @Test
    void unJetonFalsifieEstRefuseAvecUnProblemDetail() throws Exception {
        mvc.perform(get("/api/patients").header("Authorization", "Bearer eyJhbGciOiJSUzI1NiJ9.e30.c2lnbmF0dXJl"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void laConfirmationDUnRendezVousProduitLesAvisDuBacASable() throws Exception {
        String corps = json.writeValueAsString(java.util.Map.of("patientId", 4, "debut", prochainCreneau(10).toString(),
                "dureeMinutes", 30, "motif", "Bilan annuel", "professionnel", "Dr Ngono"));
        String cree = mvc.perform(post("/api/rendez-vous").with(utilisateur("accueil.demo", "ACCUEIL"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("PLANIFIE"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(cree).get("id").asLong();

        mvc.perform(post("/api/rendez-vous/" + id + "/confirmation").with(utilisateur("accueil.demo", "ACCUEIL")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("CONFIRME"));

        mvc.perform(get("/api/avis").param("rendezVousId", String.valueOf(id)).with(utilisateur("accueil.demo", "ACCUEIL")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[*].canal", hasItem("SMS")))
                .andExpect(jsonPath("$[*].fournisseur", hasItem("sandbox-local")))
                .andExpect(jsonPath("$[?(@.canal == 'COURRIEL')].destinataireMasque", hasItem("a***@example.com")));

        // Un deuxième rendez-vous du même professionnel sur la même plage est refusé par la chaîne de validation.
        mvc.perform(post("/api/rendez-vous").with(utilisateur("accueil.demo", "ACCUEIL"))
                        .contentType(MediaType.APPLICATION_JSON).content(corps.replace("\"patientId\":4", "\"patientId\":3")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("chevauchement"));
    }

    @Test
    void unPatientReserveDansUnePlageLibre() throws Exception {
        LocalDateTime creneau = prochainCreneau(14);
        mvc.perform(get("/api/rendez-vous/disponibilites").param("date", creneau.toLocalDate().toString())
                        .param("professionnel", "Dre Martin").with(patient(1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].debut", hasItem(creneau + ":00")));

        String corps = json.writeValueAsString(java.util.Map.of("patientId", 1, "debut", creneau.toString(),
                "dureeMinutes", 30, "motif", "Renouvellement", "professionnel", "Dre Martin"));
        mvc.perform(post("/api/rendez-vous").with(patient(2)).contentType(MediaType.APPLICATION_JSON).content(corps))
                .andExpect(status().isForbidden());
    }

    @Test
    void leRapportQuotidienParcourtLaMachineAEtats() throws Exception {
        mvc.perform(post("/api/rapports/quotidien").param("date", "2026-11-03").with(utilisateur("admin.demo", "ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statut").value("SUCCES"))
                .andExpect(jsonPath("$.etapes[*].nom", hasItem("GenererRapport")))
                .andExpect(jsonPath("$.rapport.nombreRendezVous").value(3))
                .andExpect(jsonPath("$.rapport.parStatut.CONFIRME").value(1))
                .andExpect(jsonPath("$.csv").value(org.hamcrest.Matchers.startsWith("categorie,cle,valeur")));

        mvc.perform(post("/api/rapports/quotidien").param("date", "2026-01-04").with(utilisateur("admin.demo", "ADMIN")))
                .andExpect(jsonPath("$.statut").value("AUCUN_RENDEZ_VOUS"));
    }

    @Test
    void leTableauDeBordEstReserveAuPersonnel() throws Exception {
        mvc.perform(get("/api/tableau-de-bord").with(utilisateur("accueil.demo", "ACCUEIL")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patients").isNumber());
        mvc.perform(get("/api/tableau-de-bord").with(patient(1))).andExpect(status().isForbidden());
    }

    @Test
    void uneRouteInconnueRenvoieUn404Propre() throws Exception {
        mvc.perform(get("/api/inexistant").with(utilisateur("admin.demo", "ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Ressource introuvable"));
    }
}
