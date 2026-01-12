package com.campost.dmp.security.controller;


import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.referentiel.repository.UtilisateurRepository;
import com.campost.dmp.security.service.AuditLogService;
import com.campost.dmp.security.service.PermissionEvaluator;
import com.campost.dmp.security.service.TokenService;

import java.util.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UtilisateurRepository userRepo;
    private final AuditLogService audit;
    private final TokenService tokens;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final PermissionEvaluator perms;

    public AuthController(UtilisateurRepository userRepo, AuditLogService audit, TokenService tokens, PermissionEvaluator perms) {
        this.userRepo = userRepo;
        this.audit = audit;
        this.tokens = tokens;
        this.perms = perms;
    }

    public record LoginPayload(String username, String password, Boolean isClient) {}
    public record ChangePasswordPayload(String oldPassword, String newPassword) {}

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginPayload payload) {
        String stage = "start";
        try {
            stage = "validatePayload";
            if (payload == null || payload.username == null || payload.username.isBlank() || payload.password == null || payload.password.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "CREDENTIALS_REQUIRED"));
            }
            stage = "findUser";
            Optional<Utilisateur> opt = userRepo.findByLogin(payload.username);
           // if (opt.isEmpty()) return ResponseEntity.status(401).body(Map.of("error","INVALID_CREDENTIALS"));
            if (opt.isEmpty()) {
                return ResponseEntity
                        .status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of(
                                "code", "INVALID_CREDENTIALS",
                                "message", "Le login est incorrect"
                        ));
            }

            
            
            // Vérifier si l'utilisateur est un client ou un employé selon la demande
            Utilisateur u = opt.get();
            boolean isClient = Boolean.TRUE.equals(payload.isClient);
            if (isClient && u.getClientId() == null) {
                //return ResponseEntity.status(401).body(Map.of("error","CLIENT_ACCOUNT_REQUIRED"));
            	return ResponseEntity
            	        .status(HttpStatus.UNAUTHORIZED)
            	        .body(Map.of(
            	                "code", "CLIENT_NOT_FOUND",
            	                "message", "Ce client n'existe pas"
            	        ));

            } else if (!isClient && u.getClientId() != null) {
                //return ResponseEntity.status(401).body(Map.of("error","EMPLOYEE_ACCOUNT_REQUIRED"));
            	return ResponseEntity
            	        .status(HttpStatus.UNAUTHORIZED)
            	        .body(Map.of(
            	                "code", "EMPLOYEE_NOT_FOUND",
            	                "message", "Cet employé n'existe pas"
            	        ));
            }
            stage = "getUser";
            stage = "checkActive";
            if (Boolean.FALSE.equals(u.getActive())) return ResponseEntity.status(403).body(Map.of("error","USER_DISABLED"));
            stage = "checkPassword";
            String storedHash = u.getPasswordHash();
            if (storedHash == null || !encoder.matches(payload.password, storedHash)) {
                //return ResponseEntity.status(401).body(Map.of("error","INVALID_CREDENTIALS"));
                return ResponseEntity
            	        .status(HttpStatus.UNAUTHORIZED)
            	        .body(Map.of(
            	                "code", "INVALID_PASSWORD",
            	                "message", "Mot de passe Incorect"
            	        ));
            }
            stage = "issueToken";
            String token = tokens.issueToken(u.getId());
            stage = "audit";
            try { if (audit != null) audit.log("LOGIN","Utilisateur", String.valueOf(u.getId()), true, "INFO", null); } catch (Exception ignore) {}
            stage = "response";
            Map<String,Object> user = new HashMap<>();
            user.put("id", u.getId());
            user.put("login", u.getLogin());
            user.put("nom", u.getNom());
            user.put("prenom", u.getPrenom());
            user.put("agenceId", u.getAgence() != null ? u.getAgence().getId() : null);
            user.put("clientId", u.getClientId());
            user.put("mustChangePassword", Boolean.TRUE.equals(u.getMustChangePassword()));
            Map<String,Object> resp = new HashMap<>();
            resp.put("token", token);
            // charger les permissions (recharger user avec groupes)
            try {
                user.put("permissions", userRepo.findWithGroupesById(u.getId())
                        .map(perms::listPermissions)
                        .orElseGet(List::of));
            } catch (Exception ignored) {
                user.put("permissions", List.of());
            }
            resp.put("user", user);
            return ResponseEntity.ok(resp);
        } catch (Exception ex) {
            try { if (audit != null) audit.log("LOGIN","Utilisateur", null, false, "ERROR", "stage=" + stage + "; " + ex.getClass().getSimpleName() + ": " + String.valueOf(ex.getMessage())); } catch (Exception ignore) {}
            return ResponseEntity.status(500).body(Map.of(
                    "exception", ex.getClass().getSimpleName(),
                    "error", "INTERNAL_ERROR",
                    "message", String.valueOf(ex.getMessage()),
                    "stage", stage
            ));
        }
    }

    @GetMapping("/me")
    public ResponseEntity<?> me(@RequestHeader(value = "Authorization", required = false) String auth) {
        Long userId = extractUserId(auth);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error","UNAUTHORIZED"));
        return userRepo.findWithGroupesById(userId)
                .map(u -> {
                    Map<String,Object> user = new HashMap<>();
                    user.put("id", u.getId());
                    user.put("login", u.getLogin());
                    user.put("nom", u.getNom());
                    user.put("prenom", u.getPrenom());
                    user.put("agenceId", u.getAgence() != null ? u.getAgence().getId() : null);
                    user.put("clientId", u.getClientId());
                    user.put("mustChangePassword", Boolean.TRUE.equals(u.getMustChangePassword()));
                    user.put("permissions", perms.listPermissions(u));
                    return ResponseEntity.ok(user);
                })
                .orElseGet(() -> ResponseEntity.status(401).body(Map.of("error","UNAUTHORIZED")));
    }

    @PostMapping("/change-password")
    public ResponseEntity<?> changePassword(@RequestHeader(value = "Authorization", required = false) String auth,
                                            @RequestBody ChangePasswordPayload payload) {
        Long userId = extractUserId(auth);
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error","UNAUTHORIZED"));
        if (payload == null || payload.newPassword == null || payload.newPassword.isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error","PASSWORD_REQUIRED"));
        }
        Optional<Utilisateur> opt = userRepo.findById(userId);
        if (opt.isEmpty()) return ResponseEntity.status(401).body(Map.of("error","UNAUTHORIZED"));
        Utilisateur u = opt.get();
        if (payload.oldPassword != null && !payload.oldPassword.isBlank()) {
            String oldHash = u.getPasswordHash();
            if (oldHash == null || !encoder.matches(payload.oldPassword, oldHash)) {
                return ResponseEntity.status(400).body(Map.of("error","OLD_PASSWORD_INVALID"));
            }
        }
        u.setPasswordHash(encoder.encode(payload.newPassword));
        u.setMustChangePassword(Boolean.FALSE);
        userRepo.save(u);
        try { if (audit != null) audit.log("CHANGE_PASSWORD","Utilisateur", String.valueOf(u.getId()), true, "INFO", null); } catch (Exception ignore) {}
        return ResponseEntity.noContent().build();
    }

    private Long extractUserId(String auth) {
        if (auth == null || auth.isBlank()) return null;
        String token = auth.startsWith("Bearer ") ? auth.substring(7) : auth;
        return tokens.resolveUserId(token);
    }
}
