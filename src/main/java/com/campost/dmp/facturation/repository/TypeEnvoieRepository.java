package com.campost.dmp.facturation.repository;
import com.campost.dmp.facturation.entity.TypeEnvoie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TypeEnvoieRepository extends JpaRepository<TypeEnvoie, Long> {

    /* =======================
       Recherches simples
       ======================= */

    Optional<TypeEnvoie> findByCode(String code);
   

    Optional<TypeEnvoie> findByNameIgnoreCase(String name);

    boolean existsByCode(String code);

    boolean existsByNameIgnoreCase(String name);
}
