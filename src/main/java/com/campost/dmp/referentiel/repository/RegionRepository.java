package com.campost.dmp.referentiel.repository;
import com.campost.dmp.referentiel.entity.Region;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface RegionRepository
        extends JpaRepository<Region, Long>, JpaSpecificationExecutor<Region> {

    /* =======================
       Recherches simples
       ======================= */

    Optional<Region> findByName(String name);

    boolean existsByName(String name);

    /* =======================
       Recherches par Pays
       ======================= */

    List<Region> findByPaysId(Long paysId);

    List<Region> findByPaysCode(String code); // si Pays possède un champ code

    /* =======================
       Recherches combinées
       ======================= */

    Optional<Region> findByNameAndPaysId(String name, Long paysId);

}
