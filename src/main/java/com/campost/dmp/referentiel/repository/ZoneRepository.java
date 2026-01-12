package com.campost.dmp.referentiel.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.referentiel.entity.Zone;

import java.util.List;

public interface ZoneRepository extends JpaRepository<Zone, Long> {
    List<Zone> findByLibelleContainingIgnoreCaseOrCodeContainingIgnoreCase(String libelle, String code);
    //List<Zone> findByType(Zone.ZoneType type);
    List<Zone> findByPays_IdIn(List<Long> paysIds);
}
