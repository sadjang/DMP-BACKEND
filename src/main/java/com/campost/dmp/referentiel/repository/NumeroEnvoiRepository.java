package com.campost.dmp.referentiel.repository;
import com.campost.dmp.referentiel.entity.NumeroEnvoi;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NumeroEnvoiRepository extends JpaRepository<NumeroEnvoi, Long> {

    /**
     * Récupérer un numéro d’envoi par son nom
     */
    Optional<NumeroEnvoi> findByName(String name);

    /**
     * Récupérer le numéro d’envoi actif par son nom
     */
    Optional<NumeroEnvoi> findByNameAndActifTrue(String name);

    /**
     * Vérifier l’existence d’un numéro d’envoi par son nom
     */
    boolean existsByName(String name);
}
