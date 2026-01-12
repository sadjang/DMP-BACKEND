package com.campost.dmp.referentiel.repository;


import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.administrateur.entity.Utilisateur;

import java.util.List;
import java.util.Optional;

public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {
    Optional<Utilisateur> findByLogin(String login);
    boolean existsByLogin(String login);
    boolean existsByMatricule(String matricule);
    Optional<Utilisateur> findByClientId(Long clientId);

    @EntityGraph(attributePaths = {"agence", "groupes"})
    List<Utilisateur> findAll();

    @EntityGraph(attributePaths = {"groupes", "agence"})
    Optional<Utilisateur> findWithGroupesById(Long id); 
    @EntityGraph(attributePaths = {"groupes", "agence"})
    List<Utilisateur> findByClientIdIsNull();
}
