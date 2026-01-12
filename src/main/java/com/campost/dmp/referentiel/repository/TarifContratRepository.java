package com.campost.dmp.referentiel.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campost.dmp.referentiel.entity.TarifContrat;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.util.List;
import java.math.BigDecimal;

public interface TarifContratRepository extends JpaRepository<TarifContrat, Long> {

    @Query("select t from TarifContrat t where t.poids_inf <= :poids and t.poids_sup >= :poids order by t.poids_inf desc")
    Optional<TarifContrat> findBracket(@Param("poids") double poids);

    @Query("select t from TarifContrat t where not (t.poids_sup <= :inf or t.poids_inf >= :sup) order by t.poids_inf asc")
    List<TarifContrat> findOverlap(@Param("inf") BigDecimal inf, @Param("sup") BigDecimal sup);

    @Query("select t from TarifContrat t where (:inf is null or :sup is null or not (t.poids_sup <= :inf or t.poids_inf >= :sup))")
    Page<TarifContrat> findAllFiltered(@Param("inf") BigDecimal inf, @Param("sup") BigDecimal sup, Pageable pageable);
}
