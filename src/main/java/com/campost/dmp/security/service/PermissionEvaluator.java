package com.campost.dmp.security.service;



import org.springframework.stereotype.Service;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.referentiel.entity.AppMenu;
import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.referentiel.entity.GroupePermission;
import com.campost.dmp.referentiel.repository.AppMenuRepository;
import com.campost.dmp.referentiel.repository.GroupePermissionRepository;

import lombok.RequiredArgsConstructor;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class PermissionEvaluator {
    private final GroupePermissionRepository gpRepo;
    private final AppMenuRepository menuRepo;

    /*public PermissionEvaluator(GroupePermissionRepository gpRepo, AppMenuRepository menuRepo) {
        this.gpRepo = gpRepo;
        this.menuRepo = menuRepo;
    }*/

    public static class MenuPermission {
        public String menuCode;
        public boolean canView;
        public boolean canAdd;
        public boolean canEdit;
        public boolean canDelete;
        public boolean canValidate;
        public boolean canPrint;
    }

    public boolean has(Utilisateur u, String menuCode, String capability) {
        if (u == null || menuCode == null || capability == null) return false;
        // ADMIN shortcut by group code contains ADMIN
        if (u.getGroupes() != null) {
            for (Groupe g : u.getGroupes()) {
                if (g.getCode() != null && g.getCode().toUpperCase().contains("ADMIN")) return true;
            }
        }
        Optional<AppMenu> menuOpt = menuRepo.findByCode(menuCode);
        if (menuOpt.isEmpty()) return false;
        AppMenu menu = menuOpt.get();
        Map<Long, GroupePermission> perms = loadPermissions(u);
        for (GroupePermission gp : perms.values()) {
            if (gp.getMenu() != null && Objects.equals(gp.getMenu().getId(), menu.getId())) {
                return switch (capability.toLowerCase()) {
                    case "view" -> Boolean.TRUE.equals(gp.getCanView());
                    case "add" -> Boolean.TRUE.equals(gp.getCanAdd());
                    case "edit" -> Boolean.TRUE.equals(gp.getCanEdit());
                    case "delete" -> Boolean.TRUE.equals(gp.getCanDelete());
                    case "validate" -> Boolean.TRUE.equals(gp.getCanValidate());
                    case "print" -> Boolean.TRUE.equals(gp.getCanPrint());
                    default -> false;
                };
            }
        }
        return false;
    }

    public List<MenuPermission> listPermissions(Utilisateur u) {
        boolean isAdmin = false;
        if (u != null && u.getGroupes() != null) {
            for (Groupe g : u.getGroupes()) {
                if (g.getCode() != null && g.getCode().toUpperCase().contains("ADMIN")) { isAdmin = true; break; }
            }
        }
        Map<Long, GroupePermission> perms = loadPermissions(u);
        Map<Long, AppMenu> menus = menuRepo.findAll().stream().collect(Collectors.toMap(AppMenu::getId, m -> m));
        List<MenuPermission> out = new ArrayList<>();
        for (Map.Entry<Long, AppMenu> e : menus.entrySet()) {
            AppMenu m = e.getValue();
            GroupePermission gp = perms.get(e.getKey());
            MenuPermission mp = new MenuPermission();
            mp.menuCode = m.getCode();
            if (isAdmin) {
                mp.canView = true; mp.canAdd = true; mp.canEdit = true; mp.canDelete = true; mp.canValidate = true; mp.canPrint = true;
            } else {
                mp.canView = gp != null && Boolean.TRUE.equals(gp.getCanView());
                mp.canAdd = gp != null && Boolean.TRUE.equals(gp.getCanAdd());
                mp.canEdit = gp != null && Boolean.TRUE.equals(gp.getCanEdit());
                mp.canDelete = gp != null && Boolean.TRUE.equals(gp.getCanDelete());
                mp.canValidate = gp != null && Boolean.TRUE.equals(gp.getCanValidate());
                mp.canPrint = gp != null && Boolean.TRUE.equals(gp.getCanPrint());
            }
            out.add(mp);
        }
        return out;
    }

    private Map<Long, GroupePermission> loadPermissions(Utilisateur u) {
        Map<Long, GroupePermission> result = new HashMap<>();
        if (u == null || u.getGroupes() == null) return result;
        for (Groupe g : u.getGroupes()) {
            List<GroupePermission> list = gpRepo.findByGroupe(g);
            for (GroupePermission gp : list) {
                if (gp.getMenu() != null) {
                    // If multiple groups grant, merge with OR
                    GroupePermission cur = result.get(gp.getMenu().getId());
                    if (cur == null) {
                        result.put(gp.getMenu().getId(), gp);
                    } else {
                        cur.setCanView(Boolean.TRUE.equals(cur.getCanView()) || Boolean.TRUE.equals(gp.getCanView()));
                        cur.setCanAdd(Boolean.TRUE.equals(cur.getCanAdd()) || Boolean.TRUE.equals(gp.getCanAdd()));
                        cur.setCanEdit(Boolean.TRUE.equals(cur.getCanEdit()) || Boolean.TRUE.equals(gp.getCanEdit()));
                        cur.setCanDelete(Boolean.TRUE.equals(cur.getCanDelete()) || Boolean.TRUE.equals(gp.getCanDelete()));
                        cur.setCanValidate(Boolean.TRUE.equals(cur.getCanValidate()) || Boolean.TRUE.equals(gp.getCanValidate()));
                        cur.setCanPrint(Boolean.TRUE.equals(cur.getCanPrint()) || Boolean.TRUE.equals(gp.getCanPrint()));
                    }
                }
            }
        }
        return result;
    }
}
