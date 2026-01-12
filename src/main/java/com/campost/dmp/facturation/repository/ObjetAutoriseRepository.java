package com.campost.dmp.facturation.repository;

import com.campost.dmp.facturation.entity.ObjetAutorise;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ObjetAutoriseRepository extends JpaRepository<ObjetAutorise, Long> {

    /* =======================
       Recherches simples
       ======================= */

    Optional<ObjetAutorise> findByName(String name);

    boolean existsByName(String name);

    /* =======================
       Recherches textuelles
       ======================= */

   // List<ObjetAutorise> findByNameContainingIgnoreCase(String keyword);
    @Query("""
            SELECT o
            FROM ObjetAutorise o
            WHERE
                LOWER(o.name) LIKE LOWER(CONCAT('%', :keyword, '%'))
                OR LOWER(o.description) LIKE LOWER(CONCAT('%', :keyword, '%'))
        """)
        List<ObjetAutorise> search(@Param("keyword") String keyword);
}
