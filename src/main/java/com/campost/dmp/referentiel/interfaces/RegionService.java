package com.campost.dmp.referentiel.interfaces;

import com.campost.dmp.referentiel.entity.Region;

import java.util.List;
import java.util.Optional;

public interface RegionService {

    /* =======================
       CRUD
       ======================= */

    Region create(Region region);

    Region update(Long id, Region region);

    void delete(Long id);

    Region findById(Long id);

    List<Region> findAll();

    /* =======================
       Recherches métier
       ======================= */

    Optional<Region> findByName(String name);

    boolean existsByName(String name);

    List<Region> findByPays(Long paysId);
}
