package com.cliniflow.avis;

import com.cliniflow.contrats.Canal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AvisRepository extends JpaRepository<AvisPatient, Long> {

    List<AvisPatient> findTop100ByOrderByTraiteLeDesc();

    List<AvisPatient> findByRendezVousIdOrderByTraiteLeDesc(Long rendezVousId);

    boolean existsByEvenementIdAndCanal(UUID evenementId, Canal canal);

    long countByTraiteLeGreaterThanEqual(Instant depuis);
}
