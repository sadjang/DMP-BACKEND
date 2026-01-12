package com.campost.dmp.security.service;


import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campost.dmp.referentiel.entity.AppMenu;
import com.campost.dmp.referentiel.repository.AppMenuRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MenuRegistryService {
    private final AppMenuRepository menuRepo;

   /* public MenuRegistryService(AppMenuRepository menuRepo) {
        this.menuRepo = menuRepo;
    }*/

    @Transactional
    public AppMenu ensureMenu(String code, String libelle) {
        return menuRepo.findByCode(code).orElseGet(() -> {
            AppMenu m = new AppMenu();
            m.setCode(code);
            m.setLibelle(libelle != null ? libelle : code);
            m.setDescription(null);
            return menuRepo.save(m);
        });
    }
}
