package com.campost.dmp.facturation.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.facturation.entity.EnvoiPaiement;

import java.util.List;

public interface EnvoiPaiementRepository extends JpaRepository<EnvoiPaiement, Long> {
    List<EnvoiPaiement> findByEnvoiId(Long envoiId);
}
