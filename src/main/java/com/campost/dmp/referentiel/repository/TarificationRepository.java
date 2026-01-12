package com.campost.dmp.referentiel.repository;



import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.referentiel.entity.Tarification;


public interface TarificationRepository extends JpaRepository<Tarification, Long> {
	Optional<Tarification> findByName(String name);

}
