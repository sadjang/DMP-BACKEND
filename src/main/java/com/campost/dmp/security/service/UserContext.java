package com.campost.dmp.security.service;


import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.referentiel.entity.Groupe;
import jakarta.servlet.http.HttpServletRequest;

public class UserContext {

    public static Utilisateur getCurrentUser(HttpServletRequest request) {
        Object uo = request.getAttribute("auth.user");
        if (uo instanceof Utilisateur u) {
            return u;
        }
        return null;
    }

    public static Scope resolveScope(Utilisateur u) {
        if (u == null) {
            return Scope.GLOBAL; // par défaut, ou à adapter selon ta politique
        }

        // Super admin : tout groupe dont le code contient "ADMIN" => portée globale
        if (isAdmin(u)) {
            return Scope.GLOBAL;
        }

        boolean isDg = hasGroup(u, "ROLE_DG");
        boolean isDelegue = hasGroup(u, "ROLE_DELEGUE_REGION");
        boolean isChef = hasGroup(u, "ROLE_CHEF_AGENCE");

        if (isDg) return Scope.GLOBAL;
        if (isDelegue) return Scope.REGION;
        if (isChef) return Scope.AGENCE;

        return Scope.USER;
    }

    private static boolean hasGroup(Utilisateur u, String code) {
        if (u.getGroupes() == null) return false;
        for (Groupe g : u.getGroupes()) {
            if (g.getCode() != null && g.getCode().equalsIgnoreCase(code)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isAdmin(Utilisateur u) {
        if (u.getGroupes() == null) return false;
        for (Groupe g : u.getGroupes()) {
            String c = g.getCode();
            if (c != null && c.toUpperCase().contains("ADMIN")) {
                return true;
            }
        }
        return false;
    }
}
