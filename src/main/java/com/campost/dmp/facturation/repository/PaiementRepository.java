package com.campost.dmp.facturation.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.facturation.entity.Paiement;

import java.util.List;

public interface PaiementRepository extends JpaRepository<Paiement, Long> {
    List<Paiement> findByFactureId(Long factureId);
}
