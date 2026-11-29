package com.cliniflow.rapport;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * Les rapports s'écrivent mieux en SQL qu'en JPA : on passe donc par JDBC.
 * La requête montre trois techniques de SQL avancé :
 *  - une expression de table commune (WITH) pour nommer une étape intermédiaire;
 *  - LAG() : fonction de fenêtre qui lit la ligne précédente dans la même partition;
 *  - SUM(...) OVER () : total de toutes les lignes, sans regroupement, pour calculer un pourcentage.
 * Ces constructions existent aussi dans SQL Server et Oracle avec la même syntaxe;
 * seul EXTRACT(EPOCH ...) change (DATEDIFF(MINUTE, ...) sous SQL Server).
 */
@Repository
public class RapportRepository {

    private static final String APPELS_PAR_NIVEAU = """
            WITH appels_periode AS (
                SELECT niveau,
                       recu_le,
                       LAG(recu_le) OVER (PARTITION BY niveau ORDER BY recu_le) AS appel_precedent
                FROM appel
                WHERE recu_le >= :debut AND recu_le < :fin
            )
            SELECT niveau,
                   COUNT(*) AS nombre,
                   ROUND(100.0 * COUNT(*) / SUM(COUNT(*)) OVER (), 2) AS pourcentage,
                   ROUND(AVG(EXTRACT(EPOCH FROM (recu_le - appel_precedent)) / 60)::numeric, 1) AS duree_moyenne
            FROM appels_periode
            GROUP BY niveau
            ORDER BY niveau
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public RapportRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<AppelsParNiveau> appelsParNiveau(OffsetDateTime debut, OffsetDateTime fin) {
        return jdbc.query(APPELS_PAR_NIVEAU, Map.of("debut", debut, "fin", fin), (rs, i) -> {
            // wasNull() porte sur la dernière colonne lue : il faut l'appeler juste après duree_moyenne.
            double valeur = rs.getDouble("duree_moyenne");
            Double duree = rs.wasNull() ? null : valeur;
            return new AppelsParNiveau(
                    rs.getInt("niveau"),
                    rs.getLong("nombre"),
                    rs.getDouble("pourcentage"),
                    duree);
        });
    }
}
