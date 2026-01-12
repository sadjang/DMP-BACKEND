package com.campost.dmp.referentiel.repository;

import com.campost.dmp.referentiel.entity.Arrondissement;
import com.campost.dmp.referentiel.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ArrondissementRepository extends JpaRepository<Arrondissement, Long> {

    /* =======================
       Recherches simples
       ======================= */

    Optional<Arrondissement> findByName(String name);

    boolean existsByName(String name);

    /* =======================
       Filtres métier
       ======================= */

    /**
     * Tous les arrondissements d’une région
     */
    List<Arrondissement> findByRegion(Region region);

    /**
     * Variante avec l’ID de la région
     */
    List<Arrondissement> findByRegion_Id(Long regionId);

    /**
     * Recherche par nom + région (évite les doublons)
     */
    Optional<Arrondissement> findByNameAndRegion(String name, Region region);
    

    @Query("""
        SELECT a
        FROM Arrondissement a
        JOIN a.region r
        JOIN r.pays p
        WHERE p.id = :paysId
        ORDER BY a.name
    """)
    List<Arrondissement> findByPaysId(@Param("paysId") Long paysId);
}
