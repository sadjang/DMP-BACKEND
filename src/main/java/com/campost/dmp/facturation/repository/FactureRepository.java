package com.campost.dmp.facturation.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.facturation.entity.Facture;

import java.util.Optional;

public interface FactureRepository extends JpaRepository<Facture, Long> {
    Optional<Facture> findByNumero(String numero);
}
