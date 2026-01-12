package com.campost.dmp.facturation.interfaces;

import com.campost.dmp.facturation.entity.ObjetAutorise;

import java.util.List;
import java.util.Optional;

public interface ObjetAutoriseService {

    /* =======================
       CRUD
       ======================= */

    ObjetAutorise create(ObjetAutorise objetAutorise);

    ObjetAutorise update(Long id, ObjetAutorise objetAutorise);

    Optional<ObjetAutorise> findById(Long id);

    List<ObjetAutorise> findAll();

    void delete(Long id);

    /* =======================
       Méthodes métier
       ======================= */

    Optional<ObjetAutorise> findByName(String name);

    boolean existsByName(String name);

    List<ObjetAutorise> searchByName(String keyword);
}
