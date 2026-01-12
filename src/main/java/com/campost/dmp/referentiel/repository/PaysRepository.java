package com.campost.dmp.referentiel.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.referentiel.entity.Pays;

import java.util.List;
import java.util.Optional;

public interface PaysRepository extends JpaRepository<Pays, Long> {
    Optional<Pays> findByCode(String code);
    List<Pays> findByNomContainingIgnoreCaseOrCodeContainingIgnoreCase(String nom, String code);
}
