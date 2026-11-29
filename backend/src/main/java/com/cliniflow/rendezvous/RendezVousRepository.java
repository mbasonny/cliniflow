package com.cliniflow.rendezvous;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long> {

    /**
     * @EntityGraph charge le patient dans la même requête (jointure).
     * Sans lui, afficher 40 rendez-vous déclencherait 40 requêtes de plus : le problème N+1.
     */
    @EntityGraph(attributePaths = "patient")
    List<RendezVous> findByDebutGreaterThanEqualAndDebutLessThanOrderByDebut(LocalDateTime debut, LocalDateTime fin);

    @EntityGraph(attributePaths = "patient")
    List<RendezVous> findByPatientIdOrderByDebutDesc(Long patientId);

    @EntityGraph(attributePaths = "patient")
    List<RendezVous> findTop6ByFinGreaterThanAndStatutInOrderByDebut(LocalDateTime apres, Collection<StatutRendezVous> statuts);

    /**
     * Deux plages [a, b) et [c, d) se chevauchent si a < d et b > c.
     * Les rendez-vous annulés ne bloquent pas l'agenda.
     */
    boolean existsByProfessionnelAndStatutNotAndDebutLessThanAndFinGreaterThan(
            String professionnel, StatutRendezVous statutExclu, LocalDateTime fin, LocalDateTime debut);
}
