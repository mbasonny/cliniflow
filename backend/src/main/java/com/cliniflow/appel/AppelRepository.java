package com.cliniflow.appel;

import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppelRepository extends JpaRepository<Appel, Long> {

    @EntityGraph(attributePaths = "patient")
    List<Appel> findByRecuLeGreaterThanEqualAndRecuLeLessThanOrderByRecuLeDesc(Instant debut, Instant fin);
}
