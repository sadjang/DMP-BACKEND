package com.campost.dmp.referentiel.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.referentiel.entity.Groupe;

import java.util.Optional;

public interface GroupeRepository extends JpaRepository<Groupe, Long> {
    Optional<Groupe> findByCode(String code);
    boolean existsByCode(String code);
}
