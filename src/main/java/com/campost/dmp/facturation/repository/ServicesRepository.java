package com.campost.dmp.facturation.repository;

import com.campost.dmp.facturation.entity.Services;
import com.campost.dmp.facturation.entity.TypeEnvoie;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ServicesRepository extends JpaRepository<Services, Long> {

    /* =======================
       Recherches simples
       ======================= */

    Optional<Services> findByName(String name);

    Optional<Services> findByCode(String code);

    boolean existsByName(String name);

    boolean existsByCode(String code);

    /* =======================
       Chargement COMPLET
       ======================= */

    /**
     * Tous les services avec TypeEnvoie + Tarification
     */
    @Override
    @EntityGraph(attributePaths = {"typeEnvoi", "tarification"})
    List<Services> findAll();

    /**
     * Services par type d’envoi (objet)
     */
    @EntityGraph(attributePaths = {"typeEnvoi", "tarification"})
    List<Services> findByTypeEnvoi(TypeEnvoie typeEnvoi);

    /**
     * Services par type d’envoi (ID)
     */
    @EntityGraph(attributePaths = {"typeEnvoi", "tarification"})
    List<Services> findByTypeEnvoi_Id(Long typeEnvoiId);

    /**
     * Services par tarification
     */
    @EntityGraph(attributePaths = {"typeEnvoi", "tarification"})
    List<Services> findByTarification_Id(Long tarificationId);
}
