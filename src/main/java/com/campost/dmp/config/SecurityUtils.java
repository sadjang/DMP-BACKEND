package com.campost.dmp.config;

import org.springframework.security.core.Authentication;

import com.campost.dmp.administrateur.entity.Utilisateur;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;

public final class SecurityUtils {

    private SecurityUtils() {
        // empêche l’instanciation
    }

    public static boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
    
    public static Utilisateur currentUser(Authentication authentication) {
        if (!isAuthenticated(authentication)) {
            throw new AccessDeniedException("Utilisateur non authentifié");
        }

        Object principal = authentication.getPrincipal();
        if (!(principal instanceof Utilisateur user)) {
            throw new AccessDeniedException("Principal invalide");
        }

        return user;
    }
}
