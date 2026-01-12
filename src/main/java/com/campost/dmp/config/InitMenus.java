package com.campost.dmp.config;

import com.campost.dmp.referentiel.entity.AppMenu;
import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.referentiel.entity.GroupePermission;
import com.campost.dmp.referentiel.repository.AppMenuRepository;
import com.campost.dmp.referentiel.repository.GroupePermissionRepository;
import com.campost.dmp.referentiel.repository.GroupeRepository;
import com.campost.dmp.security.service.MenuRegistryService;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import java.util.ArrayList;
import java.util.List;

@Component
@Order(20)
public class InitMenus {
    private final MenuRegistryService menus;
    private final GroupeRepository groupeRepo;
    private final AppMenuRepository menuRepo;
    private final GroupePermissionRepository gpRepo;

    public InitMenus(MenuRegistryService menus, GroupeRepository groupeRepo, AppMenuRepository menuRepo, GroupePermissionRepository gpRepo) {
        this.menus = menus;
        this.groupeRepo = groupeRepo;
        this.menuRepo = menuRepo;
        this.gpRepo = gpRepo;
    }

    private void grantClientPortal(Groupe g) {
        AppMenu envois = menuRepo.findByCode("ENVOIS").orElse(null);
        AppMenu agences = menuRepo.findByCode("AGENCES").orElse(null);
        AppMenu zones = menuRepo.findByCode("ZONES").orElse(null);
        AppMenu tarifs = menuRepo.findByCode("TARIFS").orElse(null);
        List<GroupePermission> toSave = new ArrayList<>();
        if (envois != null) {
            GroupePermission gp = gpRepo.findByGroupeAndMenu(g, envois).orElseGet(() -> { var x = new GroupePermission(); x.setGroupe(g); x.setMenu(envois); return x; });
            gp.setCanView(true); gp.setCanAdd(true);
            toSave.add(gp);
        }
        if (agences != null) {
            GroupePermission gp = gpRepo.findByGroupeAndMenu(g, agences).orElseGet(() -> { var x = new GroupePermission(); x.setGroupe(g); x.setMenu(agences); return x; });
            gp.setCanView(true);
            toSave.add(gp);
        }
        if (zones != null) {
            GroupePermission gp = gpRepo.findByGroupeAndMenu(g, zones).orElseGet(() -> { var x = new GroupePermission(); x.setGroupe(g); x.setMenu(zones); return x; });
            gp.setCanView(true);
            toSave.add(gp);
        }
        if (tarifs != null) {
            GroupePermission gp = gpRepo.findByGroupeAndMenu(g, tarifs).orElseGet(() -> { var x = new GroupePermission(); x.setGroupe(g); x.setMenu(tarifs); return x; });
            gp.setCanView(true);
            toSave.add(gp);
        }
        if (!toSave.isEmpty()) gpRepo.saveAll(toSave);
    }

    @PostConstruct
    public void init() {
        // Enregistrer automatiquement les menus fonctionnels actuels
        ensure("AGENCES", "Agences");
        ensure("USERS", "Utilisateurs");
        ensure("TARIFS", "Tarifs");
        ensure("ZONES", "Zones");
        ensure("TYPES_CLIENTS", "Types clients");
        ensure("TAUX", "Taux");
        // Menus complémentaires utilisés dans le front
        ensure("POSTES_AGENCE", "Postes Agence");
        ensure("ENVOIS", "Envois");
        ensure("CLIENTS", "Clients");
        ensure("BONS", "Bons");
        ensure("GROUPS", "Groupes");
        ensure("PERMISSIONS", "Droits");
        ensure("JOURNAL", "Journal");

        // Accorder tous les droits au groupe ADMIN
        groupeRepo.findByCode("ADMIN").ifPresent(admin -> grantAllToGroup(admin));

        // Accorder des droits de base au(x) groupe(s) CLIENT pour le portail (code contenant 'CLIENT')
        try {
            for (Groupe g : groupeRepo.findAll()) {
                String code = g.getCode();
                if (code != null && code.toUpperCase().contains("CLIENT")) {
                    grantClientPortal(g);
                }
            }
        } catch (Exception ignored) {}
    }

    private void ensure(String code, String libelle) {
        menus.ensureMenu(code, libelle);
    }

    private void grantAllToGroup(Groupe g) {
        List<AppMenu> all = menuRepo.findAll();
        List<GroupePermission> toSave = new ArrayList<>();
        for (AppMenu m : all) {
            GroupePermission gp = gpRepo.findByGroupeAndMenu(g, m).orElseGet(() -> {
                GroupePermission x = new GroupePermission();
                x.setGroupe(g);
                x.setMenu(m);
                return x;
            });
            gp.setCanView(true);
            gp.setCanAdd(true);
            gp.setCanEdit(true);
            gp.setCanDelete(true);
            gp.setCanValidate(true);
            gp.setCanPrint(true);
            toSave.add(gp);
        }
        if (!toSave.isEmpty()) gpRepo.saveAll(toSave);
    }
}
