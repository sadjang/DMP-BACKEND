package com.campost.dmp.referentiel.repository;



import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campost.dmp.referentiel.entity.TarifPays;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.util.List;

public interface TarifPaysRepository extends JpaRepository<TarifPays, Long> {
    List<TarifPays> findByPays_Id(Long paysId);

    @Query("select t from TarifPays t where t.pays.id = :paysId and not (t.poidsSup <= :inf or t.poidsInf >= :sup) order by t.poidsInf asc")
    List<TarifPays> findOverlap(@Param("paysId") Long paysId, @Param("inf") BigDecimal inf, @Param("sup") BigDecimal sup);

    @Query("select t from TarifPays t where t.pays.id = :paysId and t.poidsInf <= :poids and t.poidsSup > :poids order by t.poidsInf desc")
    List<TarifPays> findBracket(@Param("paysId") Long paysId, @Param("poids") BigDecimal poids);

    @Query("select t from TarifPays t where (:paysId is null or t.pays.id = :paysId) and (:inf is null or :sup is null or not (t.poidsSup <= :inf or t.poidsInf >= :sup))")
    Page<TarifPays> findAllFiltered(@Param("paysId") Long paysId, @Param("inf") BigDecimal inf, @Param("sup") BigDecimal sup, Pageable pageable);
}
