package com.campost.dmp.config;

import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.referentiel.repository.UtilisateurRepository;
import com.campost.dmp.security.service.TokenService;
import com.campost.dmp.security.service.PermissionEvaluator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final TokenService tokens;
    private final UtilisateurRepository userRepo;
    private final PermissionEvaluator permissionEvaluator;

    public AuthInterceptor(TokenService tokens, UtilisateurRepository userRepo, PermissionEvaluator permissionEvaluator) {
        this.tokens = tokens;
        this.userRepo = userRepo;
        this.permissionEvaluator = permissionEvaluator;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String path = request.getRequestURI();
        System.out.println("lsdkjfoisfidsqf sifskjflskdf kldsj------------------------");
        if (path == null) path = "";
        // Laisser passer les preflight CORS sans auth
        /*if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return false;
        }*/
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        // Autoriser l'auth et les ressources statiques
        if (path.startsWith("/api/auth")) return true;
        
       
        // Optionnel: autoriser health
        if (path.startsWith("/actuator/health")) return true;

        String auth = request.getHeader("Authorization");
        if (auth == null || auth.isBlank()) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"UNAUTHORIZED\"}");
            return false;
        }
        String token = auth.startsWith("Bearer ") ? auth.substring(7) : auth;
        Long userId = tokens.resolveUserId(token);
        if (userId == null) {
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json"); 
            response.getWriter().write("{\"error\":\"UNAUTHORIZED\"}");
            return false;
        }
        Utilisateur user = userRepo.findWithGroupesById(userId).orElse(null);
        if (user == null || Boolean.FALSE.equals(user.getActive())) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN); 
            response.setContentType("application/json");
            response.getWriter().write("{\"error\":\"USER_DISABLED\"}");
            return false;
        }

        // Espace client (portail) : autoriser les appels GET sur /api/factures** et /api/tracking**
        // sans contrôle RBAC, tout en restant limités au client connecté dans les contrôleurs.
        if ("GET".equalsIgnoreCase(request.getMethod())
                && user.getClientId() != null
                && (path.startsWith("/api/factures") || path.startsWith("/api/tracking"))) {
            request.setAttribute("auth.user", user);
            return true;
        }

        // RBAC fin: résolution du menu/capacité requis selon le chemin et la méthode
        RequiredPerm rp = resolveRequiredPermission(path, request.getMethod());
        if (rp != null) {
            if (!permissionEvaluator.has(user, rp.menuCode, rp.capability)) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.getWriter().write("{\"error\":\"ACCESS_DENIED\"}");
                return false;
            }
        }

        // OK
        request.setAttribute("auth.user", user);
        return true;
    }

    private static class RequiredPerm {
        String menuCode;
        String capability; // view|add|edit|delete|validate|print
        RequiredPerm(String menuCode, String capability) { this.menuCode = menuCode; this.capability = capability; }
    }

    private RequiredPerm resolveRequiredPermission(String path, String method) {
        if (path == null) return null;
        String p = path.toLowerCase();
        String m = method == null ? "GET" : method.toUpperCase();
        // Agences
        if (p.matches("^/api/agences$")) {
            if (m.equals("GET")) return new RequiredPerm("AGENCES", "view");
            if (m.equals("POST")) return new RequiredPerm("AGENCES", "add");
        }
        if (p.matches("^/api/agences/\\d+$")) {
            if (m.equals("GET")) return new RequiredPerm("AGENCES", "view");
            if (m.equals("PUT") || m.equals("PATCH")) return new RequiredPerm("AGENCES", "edit");
            if (m.equals("DELETE")) return new RequiredPerm("AGENCES", "delete");
        }
        if (p.matches("^/api/agences/\\d+/(activer|desactiver)$")) {
            return new RequiredPerm("AGENCES", "edit");
        }
        // Users
        if (p.matches("^/api/users$")) {
            if (m.equals("GET")) return new RequiredPerm("USERS", "view");
            if (m.equals("POST")) return new RequiredPerm("USERS", "add");
        }
        if (p.matches("^/api/users/\\d+$")) {
            if (m.equals("GET")) return new RequiredPerm("USERS", "view");
            if (m.equals("PUT") || m.equals("PATCH")) return new RequiredPerm("USERS", "edit");
            if (m.equals("DELETE")) return new RequiredPerm("USERS", "delete");
        }
        if (p.matches("^/api/users/\\d+/(toggle-active|reset-password|set-password)$")) {
            return new RequiredPerm("USERS", "edit");
        }
        // Tarifs
        if (p.startsWith("/api/tarifs")) {
            if (m.equals("GET")) return new RequiredPerm("TARIFS", "view");
            if (m.equals("POST")) return new RequiredPerm("TARIFS", "add");
            if (m.equals("PUT") || m.equals("PATCH")) return new RequiredPerm("TARIFS", "edit");
            if (m.equals("DELETE")) return new RequiredPerm("TARIFS", "delete");
        }
        // Zones
        if (p.startsWith("/api/zones")) {
            if (m.equals("GET")) return new RequiredPerm("ZONES", "view");
            if (m.equals("POST")) return new RequiredPerm("ZONES", "add");
            if (m.equals("PUT") || m.equals("PATCH")) return new RequiredPerm("ZONES", "edit");
            if (m.equals("DELETE")) return new RequiredPerm("ZONES", "delete");
        }
        // Types clients
        if (p.startsWith("/api/types-clients")) {
            if (m.equals("GET")) return new RequiredPerm("TYPES_CLIENTS", "view");
            if (m.equals("POST")) return new RequiredPerm("TYPES_CLIENTS", "add");
            if (m.equals("PUT") || m.equals("PATCH")) return new RequiredPerm("TYPES_CLIENTS", "edit");
            if (m.equals("DELETE")) return new RequiredPerm("TYPES_CLIENTS", "delete");
        }
        // Taux
        if (p.startsWith("/api/taux")) {
            if (m.equals("GET")) return new RequiredPerm("TAUX", "view");
            if (m.equals("POST")) return new RequiredPerm("TAUX", "add");
            if (m.equals("PUT") || m.equals("PATCH")) return new RequiredPerm("TAUX", "edit");
            if (m.equals("DELETE")) return new RequiredPerm("TAUX", "delete");
        }
       
        // Fallback générique
        if (p.startsWith("/api/")) {
            String rest = p.substring("/api/".length());
            String first = rest.split("/", 2)[0];
            if (first != null && !first.isBlank()) {
                String code = first.toUpperCase().replace('-', '_');
                // activer/desactiver => edit
                if (p.matches("^/api/" + java.util.regex.Pattern.quote(first) + "/\\d+/(activer|desactiver)$")) {
                    return new RequiredPerm(code, "edit");
                }
                // valider => validate (quelque soit la méthode)
                if (p.contains("/valider")) {
                    return new RequiredPerm(code, "validate");
                }
                // imprimer => print (quelque soit la méthode)
                if (p.contains("/imprimer")) {
                    return new RequiredPerm(code, "print");
                }
                // map méthode -> capability
                if (m.equals("GET")) return new RequiredPerm(code, "view");
                if (m.equals("POST")) return new RequiredPerm(code, "add");
                if (m.equals("PUT") || m.equals("PATCH")) return new RequiredPerm(code, "edit");
                if (m.equals("DELETE")) return new RequiredPerm(code, "delete");
            }
        }
        return null;
    }

    private boolean hasRoleAdmin(Utilisateur u) {
        try {
            Set<Groupe> groupes = u.getGroupes();
            if (groupes == null) return false;
            for (Groupe g : groupes) {
                String code = g.getCode();
                if (code != null && code.toUpperCase().contains("ADMIN")) return true;
            }
            return false;
        } catch (Exception e) { return false; }
    }
}
