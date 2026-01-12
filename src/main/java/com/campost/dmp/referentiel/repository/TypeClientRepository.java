package com.campost.dmp.referentiel.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.referentiel.entity.TypeClient;

public interface TypeClientRepository extends JpaRepository<TypeClient, Long> {
    boolean existsByCode(String code);
    Optional<TypeClient> findByCode(String code);
}
