package com.campost.dmp.referentiel.interfaces;
import com.campost.dmp.referentiel.entity.Arrondissement;

import java.util.List;
import java.util.Optional;

public interface ArrondissementService {

    /* =======================
       CRUD
       ======================= */

    Arrondissement create(Arrondissement arrondissement);

    Arrondissement update(Long id, Arrondissement arrondissement);

    void delete(Long id);

    Optional<Arrondissement> findById(Long id);

    List<Arrondissement> findAll();

    /* =======================
       Métier
       ======================= */

    List<Arrondissement> findByRegionId(Long regionId);

    Optional<Arrondissement> findByNameAndRegion(
            String name,
            Long regionId
    );
    List<Arrondissement> getByPays(Long paysId);

  
}
