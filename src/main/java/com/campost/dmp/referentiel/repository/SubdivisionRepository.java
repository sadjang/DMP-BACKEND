package com.campost.dmp.referentiel.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.referentiel.entity.Subdivision;

import java.util.List;
import java.util.Optional;

public interface SubdivisionRepository extends JpaRepository<Subdivision, Long> {
    List<Subdivision> findByPays_Id(Long paysId);
    List<Subdivision> findByPays_IdAndNiveau(Long paysId, Integer niveau);
    List<Subdivision> findByParent_Id(Long parentId);

    List<Subdivision> findByPays_IdAndNomContainingIgnoreCase(Long paysId, String nom);
    List<Subdivision> findByPays_IdAndNiveauAndNomContainingIgnoreCase(Long paysId, Integer niveau, String nom);
    List<Subdivision> findByPays_IdAndNiveauAndCodeContainingIgnoreCase(Long paysId, Integer niveau, String code);

    Optional<Subdivision> findByPays_IdAndCode(Long paysId, String code);
    Optional<Subdivision> findByCode(String code);

    long countByPays_Id(Long paysId);
}
