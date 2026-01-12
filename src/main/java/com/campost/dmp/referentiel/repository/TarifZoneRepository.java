package com.campost.dmp.referentiel.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campost.dmp.referentiel.entity.TarifZone;

import java.util.List;
import java.math.BigDecimal;

public interface TarifZoneRepository extends JpaRepository<TarifZone, Long> {

    @Query("select t from TarifZone t where t.zoneId = :zoneId and t.poidsInf <= :poids and t.poidsSup >= :poids order by t.poidsInf desc")
    List<TarifZone> findBracket(@Param("zoneId") Long zoneId, @Param("poids") double poids);

    List<TarifZone> findByZoneIdOrderByPoidsSupDesc(Long zoneId);

    List<TarifZone> findByZoneId(Long zoneId);
   

    @Query("select t from TarifZone t where t.zoneId = :zoneId and not (t.poidsSup <= :inf or t.poidsInf >= :sup) order by t.poidsInf asc")
    List<TarifZone> findOverlap(@Param("zoneId") Long zoneId, @Param("inf") BigDecimal inf, @Param("sup") BigDecimal sup);
}
