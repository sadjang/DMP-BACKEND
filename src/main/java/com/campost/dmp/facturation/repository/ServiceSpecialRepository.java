package com.campost.dmp.facturation.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.facturation.entity.ServiceSpecial;

import java.util.Optional;

public interface ServiceSpecialRepository extends JpaRepository<ServiceSpecial, Long> {
    //Optional<ServiceSpecialAgence> findByAgenceIdAndCode(Long agenceId, String code);
    Optional<ServiceSpecial> findByUtilisateurIdAndCode(Long utilisateurId, String code); 
    Optional<ServiceSpecial> findByCode(String code); 
}
    