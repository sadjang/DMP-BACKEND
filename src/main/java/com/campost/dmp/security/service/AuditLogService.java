package com.campost.dmp.security.service;



import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.referentiel.repository.AppMenuRepository;
import com.campost.dmp.security.entity.AuditLog;
import com.campost.dmp.security.repository.AuditLogRepository;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AuditLogService {
    private final AuditLogRepository repo;
    private final TokenService tokens;

   /* public AuditLogService(AuditLogRepository repo, TokenService tokens) {
        this.repo = repo;
        this.tokens = tokens;
    }*/

    public void log(String action, String entity, String entityId, boolean success, String severity, String details) {
        HttpServletRequest req = currentRequest();
        Long currentUserId = currentUserId(req);
        String username = currentUsername(req);
        String ip = req != null ? clientIp(req) : null;
        String ua = req != null ? req.getHeader("User-Agent") : null;
        String ag = null;
        if (req != null) {
            ag = req.getHeader("X-Agency");
            if (ag == null || ag.isBlank()) ag = req.getHeader("X-Agence");
        }
        AuditLog log = AuditLog.builder()
                .ts(Instant.now())
                .userId(currentUserId)
                .username(username)
                .action(action)
                .entity(entity)
                .entityId(entityId)
                .outcome(success ? "SUCCESS" : "FAILURE")
                .severity(severity != null ? severity : (success ? "INFO" : "ERROR"))
                .ip(ip)
                .userAgent(ua)
                .agence(ag)
                .details(details)
                .build();
        repo.save(log);
    }

    public void logHttpOutcome(String method, String path, int status) {
        boolean success = status < 400;
        String sev = status >= 500 ? "ERROR" : (status >= 400 ? "WARN" : "INFO");
        log("HTTP_" + method, "HTTP", path, success, sev, null);
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    private Long currentUserId(HttpServletRequest req) {
        try {
            if (req != null) {
                Object uo = req.getAttribute("auth.user");
                if (uo instanceof Utilisateur u && u.getId() != null) {
                    return u.getId();
                }
                String auth = req.getHeader("Authorization");
                if (auth != null && !auth.isBlank() && tokens != null) {
                    String token = auth.startsWith("Bearer ") ? auth.substring(7) : auth;
                    Long id = tokens.resolveUserId(token);
                    if (id != null) return id;
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    private String currentUsername(HttpServletRequest req) {
        if (req != null) {
            String u = req.getHeader("X-User");
            if (u == null || u.isBlank()) u = req.getHeader("X-Login");
            if (u == null || u.isBlank()) u = req.getHeader("X-Username");
            if (u != null && !u.isBlank()) return u;
        }
        return "system";
    }

    private String clientIp(HttpServletRequest request) {
        String h = request.getHeader("X-Forwarded-For");
        if (h != null && !h.isBlank()) {
            int idx = h.indexOf(',');
            return idx > 0 ? h.substring(0, idx).trim() : h.trim();
        }
        h = request.getHeader("X-Real-IP");
        if (h != null && !h.isBlank()) return h.trim();
        return request.getRemoteAddr();
    }
}
