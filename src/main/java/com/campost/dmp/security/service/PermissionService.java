package com.campost.dmp.security.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PermissionService {
    private final JdbcTemplate jdbc;

   // public PermissionService(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    private String currentLogin() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            HttpServletRequest req = attrs.getRequest();
            String u = req.getHeader("X-User");
            if (u == null || u.isBlank()) u = req.getHeader("X-Login");
            if (u == null || u.isBlank()) u = req.getHeader("X-Username");
            if (u != null && !u.isBlank()) return u;
        }
        return null;
    }

    public boolean canView(String menuCode) {
        String login = currentLogin();
        if (login == null || login.isBlank()) return true; // fallback permissif si pas d'auth activée
        Integer n = jdbc.queryForObject(
                "select count(1) from utilisateur u " +
                "join utilisateur_groupe ug on ug.utilisateur_id=u.id " +
                "join groupe_permission gp on gp.groupe_id=ug.groupe_id " +
                "join app_menu m on m.id=gp.menu_id " +
                "where u.login=? and m.code=? and gp.can_view=1 limit 1",
                Integer.class, login, menuCode);
        return n != null && n > 0;
    }

    public boolean canPrint(String menuCode) {
        String login = currentLogin();
        if (login == null || login.isBlank()) return true;
        Integer n = jdbc.queryForObject(
                "select count(1) from utilisateur u " +
                "join utilisateur_groupe ug on ug.utilisateur_id=u.id " +
                "join groupe_permission gp on gp.groupe_id=ug.groupe_id " +
                "join app_menu m on m.id=gp.menu_id " +
                "where u.login=? and m.code=? and gp.can_print=1 limit 1",
                Integer.class, login, menuCode);
        return n != null && n > 0;
    }
}
