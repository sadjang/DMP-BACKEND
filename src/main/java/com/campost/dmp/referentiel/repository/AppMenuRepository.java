package com.campost.dmp.referentiel.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.referentiel.entity.AppMenu;

import java.util.Optional;

public interface AppMenuRepository extends JpaRepository<AppMenu, Long> {
    Optional<AppMenu> findByCode(String code);
    boolean existsByCode(String code);
}
