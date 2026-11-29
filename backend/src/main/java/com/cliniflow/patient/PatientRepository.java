package com.cliniflow.patient;

import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    boolean existsByNumeroAssuranceMaladie(String numeroAssuranceMaladie);

    /**
     * Recherche sur le nom ou le prénom, insensible à la casse.
     * Le Pageable limite le nombre de lignes lues : on ne charge jamais toute la table.
     */
    @Query("""
            select p from Patient p
            where lower(p.nom) like lower(concat('%', :texte, '%'))
               or lower(p.prenom) like lower(concat('%', :texte, '%'))
            order by p.nom, p.prenom
            """)
    List<Patient> rechercher(@Param("texte") String texte, Pageable page);
}
