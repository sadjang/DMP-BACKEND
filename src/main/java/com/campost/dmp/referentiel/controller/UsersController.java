package com.campost.dmp.referentiel.controller;



import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.referentiel.entity.Agence;
import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.GroupeRepository;
import com.campost.dmp.referentiel.repository.UtilisateurRepository;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/users")
public class UsersController {
    private final UtilisateurRepository userRepo;
    private final GroupeRepository groupeRepo;
    private final AgenceRepository agenceRepo;

    public UsersController(UtilisateurRepository userRepo, GroupeRepository groupeRepo, AgenceRepository agenceRepo) {
        this.userRepo = userRepo;
        this.groupeRepo = groupeRepo;
        this.agenceRepo = agenceRepo;
    }

    public static class AgenceMini { public Long id; public String code; public String designation; }
    public static class GroupeMini { public Long id; public String code; public String libelle; }
    public static class UserView {
        public Long id; public String matricule; public String nom; public String prenom; public String login; public Boolean active;
        public AgenceMini agence; public java.util.List<GroupeMini> groupes;
    }

    private UserView toView(Utilisateur u) {
        UserView v = new UserView();
        v.id = u.getId(); v.matricule = u.getMatricule(); v.nom = u.getNom(); v.prenom = u.getPrenom(); v.login = u.getLogin(); v.active = u.getActive();
        if (u.getAgence() != null) {
            AgenceMini a = new AgenceMini(); a.id = u.getAgence().getId(); a.code = u.getAgence().getCode(); a.designation = u.getAgence().getDesignation(); v.agence = a;
        }
        if (u.getGroupes() != null) {
            v.groupes = u.getGroupes().stream().map(g -> { GroupeMini gm = new GroupeMini(); gm.id = g.getId(); gm.code = g.getCode(); gm.libelle = g.getLibelle(); return gm; }).collect(java.util.stream.Collectors.toList());
        } else {
            v.groupes = java.util.Collections.emptyList();
        }
        return v;
    }

    @GetMapping
    @Transactional(readOnly = true)
    public ResponseEntity<?> list(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "groupId", required = false) Long groupId,
           // @RequestParam(name = "type", required = false) String type,
            @RequestParam(name = "agenceId", required = false) Long agenceId,
            @RequestParam(name = "clientId", required = false) Long clientId,
            @RequestParam(name = "active", required = false) Boolean active
    ) {
        try {
            //List<Utilisateur> all = userRepo.findAll();
        	List<Utilisateur> all = userRepo.findByClientIdIsNull();
        	
            // Filter in-memory to avoid complex repository changes
            java.util.stream.Stream<Utilisateur> stream = all.stream();
            if (q != null && !q.isBlank()) {
                String qq = q.toLowerCase();
                stream = stream.filter(u ->
                        (u.getNom() != null && u.getNom().toLowerCase().contains(qq)) ||
                        (u.getPrenom() != null && u.getPrenom().toLowerCase().contains(qq)) ||
                        (u.getLogin() != null && u.getLogin().toLowerCase().contains(qq)) ||
                        (u.getMatricule() != null && u.getMatricule().toLowerCase().contains(qq))
                );
            }
            if (groupId != null) {
                stream = stream.filter(u -> u.getGroupes() != null && u.getGroupes().stream().anyMatch(g -> Objects.equals(g.getId(), groupId)));
            }
            if (agenceId != null) {
                stream = stream.filter(u -> u.getAgence() != null && Objects.equals(u.getAgence().getId(), agenceId));
            }
            if (clientId != null) {
                try {
                    java.lang.reflect.Method m = Utilisateur.class.getMethod("getClientId");
                    stream = stream.filter(u -> {
                        try { Object val = m.invoke(u); return val != null && Objects.equals(((Number) val).longValue(), clientId); }
                        catch (Exception ignore) { return false; }
                    });
                } catch (NoSuchMethodException ex) {
                    // silently ignore if Utilisateur has no clientId
                }
            }
            if (active != null) {
                stream = stream.filter(u -> Objects.equals(u.getActive(), active));
            }
          /*  if (type != null && !type.isBlank()) {
                String t = type.toLowerCase();
                if (t.equals("client")) {
                    stream = stream.filter(u -> u.getGroupes() != null && u.getGroupes().stream().anyMatch(g -> {
                        String code = g.getCode();
                        return code != null && code.toUpperCase().contains("CLIENT");
                    }));
                } else if (t.equals("employee") || t.equals("employe") || t.equals("employé")) {
                    stream = stream.filter(u -> u.getGroupes() == null || u.getGroupes().stream().noneMatch(g -> {
                        String code = g.getCode();
                        return code != null && code.toUpperCase().contains("CLIENT");
                    }));
                }
            }*/
            List<UserView> out = stream.map(this::toView).collect(java.util.stream.Collectors.toList());
            return ResponseEntity.ok(out);
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "error", "LIST_FAILED",
                    "type", e.getClass().getName(),
                    "message", String.valueOf(e.getMessage())
            ));
        }
    }

    @GetMapping("/ping")
    @Transactional(readOnly = true)
    public ResponseEntity<?> ping() {
        try {
            long c = userRepo.count();
            return ResponseEntity.ok(java.util.Map.of("count", c));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(java.util.Map.of(
                    "error", "PING_FAILED",
                    "type", e.getClass().getName(),
                    "message", String.valueOf(e.getMessage())
            ));
        }
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody UserPayload payload) {
        try {
            if (payload.login == null || payload.login.isBlank()) return ResponseEntity.badRequest().body(Map.of("error","LOGIN_REQUIRED"));
            if (userRepo.existsByLogin(payload.login)) return ResponseEntity.status(409).body(Map.of("error","LOGIN_EXISTS"));
            if (payload.matricule != null && !payload.matricule.isBlank() && userRepo.existsByMatricule(payload.matricule)) return ResponseEntity.status(409).body(Map.of("error","MATRICULE_EXISTS"));
            Utilisateur u = new Utilisateur();
            u.setLogin(payload.login);
            u.setMatricule(payload.matricule);
            u.setNom(payload.nom);
            u.setPrenom(payload.prenom);
            u.setActive(payload.active == null ? Boolean.TRUE : payload.active);
            if (payload.agenceId != null) {
                Optional<Agence> ag = agenceRepo.findById(payload.agenceId);
                ag.ifPresent(u::setAgence);
            }
            if (payload.groupIds != null && !payload.groupIds.isEmpty()) {
                List<Groupe> groupes = groupeRepo.findAllById(payload.groupIds);
                u.setGroupes(new HashSet<>(groupes));
            }
            String pwd = payload.password == null || payload.password.isBlank() ? "changeme" : payload.password;
            String hash = new BCryptPasswordEncoder().encode(pwd);
            u.setPasswordHash(hash);
            Utilisateur saved = userRepo.save(u);
            return ResponseEntity.ok(Map.of("id", saved.getId()));
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(409).body(Map.of("error","CONSTRAINT_VIOLATION","message", ex.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of(
                    "error", "CREATE_FAILED",
                    "type", e.getClass().getName(),
                    "message", String.valueOf(e.getMessage())
            ));
        }
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody UserPayload payload) {
        return userRepo.findById(id).map(u -> {
            if (payload.login != null && !payload.login.equals(u.getLogin()) && userRepo.existsByLogin(payload.login)) {
                return ResponseEntity.status(409).body(Map.of("error","LOGIN_EXISTS"));
            }
            if (payload.matricule != null && !Objects.equals(payload.matricule, u.getMatricule()) && userRepo.existsByMatricule(payload.matricule)) {
                return ResponseEntity.status(409).body(Map.of("error","MATRICULE_EXISTS"));
            }
            if (payload.login != null) u.setLogin(payload.login);
            u.setMatricule(payload.matricule);
            u.setNom(payload.nom);
            u.setPrenom(payload.prenom);
            if (payload.active != null) u.setActive(payload.active);
            if (payload.agenceId != null) {
                Optional<Agence> ag = agenceRepo.findById(payload.agenceId);
                u.setAgence(ag.orElse(null));
            }
            if (payload.groupIds != null) {
                List<Groupe> groupes = groupeRepo.findAllById(payload.groupIds);
                u.setGroupes(new HashSet<>(groupes));
            }
            try {
                Utilisateur saved = userRepo.save(u);
                return ResponseEntity.ok(toView(saved));
            } catch (DataIntegrityViolationException ex) {
                return ResponseEntity.status(409).body(Map.of("error","CONSTRAINT_VIOLATION","message", ex.getMessage()));
            }
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @PatchMapping("/{id}/toggle-active")
    public ResponseEntity<?> toggleActive(@PathVariable Long id) {
        return userRepo.findById(id).map(u -> {
            u.setActive(Boolean.FALSE.equals(u.getActive()));
            Utilisateur saved = userRepo.save(u);
            return ResponseEntity.ok(toView(saved));
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    // Fallback POST pour environnements qui bloquent PATCH
    @PostMapping("/{id}/toggle-active")
    public ResponseEntity<?> toggleActivePost(@PathVariable Long id) {
        return toggleActive(id);
    }

    public record PasswordPayload(String newPassword) {}

    @PostMapping("/{id}/set-password")
    public ResponseEntity<?> setPassword(@PathVariable Long id, @RequestBody PasswordPayload payload) {
        if (payload == null || payload.newPassword == null || payload.newPassword.isBlank()) return ResponseEntity.badRequest().body(Map.of("error","PASSWORD_REQUIRED"));
        return userRepo.findById(id).map(u -> {
            u.setPasswordHash(new BCryptPasswordEncoder().encode(payload.newPassword));
            userRepo.save(u);
            return ResponseEntity.noContent().build();
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @PostMapping("/{id}/reset-password")
    public ResponseEntity<?> resetPassword(@PathVariable Long id) {
        return userRepo.findById(id).map(u -> {
            String temp = "123456"; // TODO: générer aléatoirement et notifier
            u.setPasswordHash(new BCryptPasswordEncoder().encode(temp));
            u.setMustChangePassword(Boolean.TRUE);
            userRepo.save(u);
            return ResponseEntity.ok(Map.of("temporaryPassword", temp));
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    public static class UserPayload {
        public String matricule;
        public String nom;
        public String prenom;
        public String login;
        public String password;
        public Boolean active;
        public Long agenceId;
        public List<Long> groupIds;
    }
}
