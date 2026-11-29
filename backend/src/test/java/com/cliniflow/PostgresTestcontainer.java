package com.cliniflow;

import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.containers.PostgreSQLContainer;

/**
 * Un seul PostgreSQL 17 (Testcontainers) pour toutes les classes de test qui en ont besoin :
 * démarré une fois par exécution de Maven, il est partagé par les contextes Spring.
 */
public interface PostgresTestcontainer {

    @ServiceConnection
    PostgreSQLContainer<?> POSTGRES = demarrer();

    private static PostgreSQLContainer<?> demarrer() {
        PostgreSQLContainer<?> conteneur = new PostgreSQLContainer<>("postgres:17-alpine");
        conteneur.start();
        return conteneur;
    }
}
