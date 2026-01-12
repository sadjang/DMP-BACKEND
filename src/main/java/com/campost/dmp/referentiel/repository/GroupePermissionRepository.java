package com.campost.dmp.referentiel.repository;


import org.springframework.data.jpa.repository.JpaRepository;

import com.campost.dmp.referentiel.entity.AppMenu;
import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.referentiel.entity.GroupePermission;

import java.util.List;
import java.util.Optional;

public interface GroupePermissionRepository extends JpaRepository<GroupePermission, Long> {
    List<GroupePermission> findByGroupe(Groupe groupe);
    Optional<GroupePermission> findByGroupeAndMenu(Groupe groupe, AppMenu menu);
}
