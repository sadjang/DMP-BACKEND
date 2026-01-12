package com.campost.dmp.facturation.repository;


import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.campost.dmp.facturation.entity.Colis;

public interface ColisRepository extends JpaRepository<Colis, Long> {
    java.util.List<Colis> findByEnvoi_Id(Long envoiId);

    @Query("select c.envoi.id as envoiId, sum(c.poids) as totalPoids from Colis c where c.envoi.id in :ids group by c.envoi.id")
    java.util.List<Object[]> sumPoidsByEnvoiIds(@Param("ids") java.util.List<Long> envoiIds);

    @Query("select c.envoi.id as envoiId, sum(c.poids) as totalPoids from Colis c group by c.envoi.id")
    java.util.List<Object[]> sumPoidsGroupByEnvoi();
}
