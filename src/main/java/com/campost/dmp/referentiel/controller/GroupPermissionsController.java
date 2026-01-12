package com.campost.dmp.referentiel.controller;



import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.AppMenu;
import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.referentiel.entity.GroupePermission;
import com.campost.dmp.referentiel.repository.AppMenuRepository;
import com.campost.dmp.referentiel.repository.GroupePermissionRepository;
import com.campost.dmp.referentiel.repository.GroupeRepository;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/groups/{groupId}/permissions")
public class GroupPermissionsController {
    private final GroupeRepository groupeRepo;
    private final AppMenuRepository menuRepo;
    private final GroupePermissionRepository gpRepo;

    public GroupPermissionsController(GroupeRepository groupeRepo, AppMenuRepository menuRepo, GroupePermissionRepository gpRepo) {
        this.groupeRepo = groupeRepo;
        this.menuRepo = menuRepo;
        this.gpRepo = gpRepo;
    }

    public record PermissionDTO(Long id, Long menuId, String menuCode, String menuLibelle,
                                Boolean canView, Boolean canAdd, Boolean canEdit, Boolean canDelete, Boolean canValidate, Boolean canPrint) {}

    @GetMapping
    public ResponseEntity<?> list(@PathVariable Long groupId) {
        Optional<Groupe> gOpt = groupeRepo.findById(groupId);
        if (gOpt.isEmpty()) return ResponseEntity.status(404).build();
        Groupe g = gOpt.get();
        List<AppMenu> menus = menuRepo.findAll();
        Map<Long, GroupePermission> byMenu = gpRepo.findByGroupe(g).stream().collect(Collectors.toMap(p -> p.getMenu().getId(), p -> p));
        List<PermissionDTO> result = new ArrayList<>();
        for (AppMenu m : menus) {
            GroupePermission p = byMenu.get(m.getId());
            result.add(new PermissionDTO(
                    p == null ? null : p.getId(),
                    m.getId(), m.getCode(), m.getLibelle(),
                    p != null && Boolean.TRUE.equals(p.getCanView()),
                    p != null && Boolean.TRUE.equals(p.getCanAdd()),
                    p != null && Boolean.TRUE.equals(p.getCanEdit()),
                    p != null && Boolean.TRUE.equals(p.getCanDelete()),
                    p != null && Boolean.TRUE.equals(p.getCanValidate()),
                    p != null && Boolean.TRUE.equals(p.getCanPrint())
            ));
        }
        return ResponseEntity.ok(result);
    }

    public static class PermissionPayload {
        public Long menuId;
        public Boolean canView;
        public Boolean canAdd;
        public Boolean canEdit;
        public Boolean canDelete;
        public Boolean canValidate;
        public Boolean canPrint;
    }

    @PutMapping
    public ResponseEntity<?> upsert(@PathVariable Long groupId, @RequestBody List<PermissionPayload> payload) {
        Optional<Groupe> gOpt = groupeRepo.findById(groupId);
        if (gOpt.isEmpty()) return ResponseEntity.status(404).build();
        Groupe g = gOpt.get();
        Map<Long, AppMenu> menus = menuRepo.findAll().stream().collect(Collectors.toMap(AppMenu::getId, m -> m));
        List<GroupePermission> toSave = new ArrayList<>();
        for (PermissionPayload pp : payload) {
            if (pp.menuId == null || !menus.containsKey(pp.menuId)) continue;
            AppMenu m = menus.get(pp.menuId);
            GroupePermission gp = gpRepo.findByGroupeAndMenu(g, m).orElseGet(() -> {
                GroupePermission x = new GroupePermission();
                x.setGroupe(g);
                x.setMenu(m);
                return x;
            });
            gp.setCanView(Boolean.TRUE.equals(pp.canView));
            gp.setCanAdd(Boolean.TRUE.equals(pp.canAdd));
            gp.setCanEdit(Boolean.TRUE.equals(pp.canEdit));
            gp.setCanDelete(Boolean.TRUE.equals(pp.canDelete));
            gp.setCanValidate(Boolean.TRUE.equals(pp.canValidate));
            gp.setCanPrint(Boolean.TRUE.equals(pp.canPrint));
            toSave.add(gp);
        }
        gpRepo.saveAll(toSave);
        return ResponseEntity.noContent().build();
    }
}
