package com.cliniflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.cache.annotation.EnableCaching;

/**
 * Point d'entrée de l'API CliniFlow.
 * Le code est organisé par fonctionnalité (patient, rendezvous, triage, fhir)
 * plutôt que par couche technique, pour qu'une équipe puisse travailler sur un
 * domaine sans toucher aux autres.
 */
@SpringBootApplication
@EnableCaching
@ConfigurationPropertiesScan
public class CliniflowApplication {

    public static void main(String[] args) {
        SpringApplication.run(CliniflowApplication.class, args);
    }
}
