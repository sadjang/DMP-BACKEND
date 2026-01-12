package com.campost.dmp.security.audit;


import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import com.campost.dmp.security.service.AuditLogService;

@Aspect
@Component
public class AuditAspect {

    private final AuditLogService audit;

    public AuditAspect(AuditLogService audit) {
        this.audit = audit;
    }
    
    @Around(
    	    "(" +
    	        "@annotation(org.springframework.web.bind.annotation.PostMapping) || " +
    	        "@annotation(org.springframework.web.bind.annotation.PutMapping) || " +
    	        "@annotation(org.springframework.web.bind.annotation.DeleteMapping)" +
    	    ") && " +
    	    "within(com.campost.dmp.security..controller..*) && " +
    	    "!within(com.campost.dmp.client.controller.ClientController) && " +
    	    "!within(com.campost.dmp.referentiel.controller.TypeClientController)"
    	)

    public Object aroundWriteEndpoints(ProceedingJoinPoint pjp) throws Throwable {
        HttpServletRequest req = currentRequest();
        String method = req != null ? req.getMethod() : "WRITE";
        String uri = req != null ? req.getRequestURI() : pjp.getSignature().toShortString();
        String entity = extractEntity(uri);
        String entityId = extractId(uri);
        try {
            Object out = pjp.proceed();
            audit.log(method + "_OK", entity, entityId, true, "INFO", null);
            return out;
        } catch (Throwable t) {
            audit.log(method + "_ERR", entity, entityId, false, "ERROR", t.getMessage());
            throw t;
        }
    }

    private HttpServletRequest currentRequest() {
        if (RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs) {
            return attrs.getRequest();
        }
        return null;
    }

    private String extractEntity(String uri) {
        if (uri == null) return null;
        // e.g. /api/clients/123 -> clients
        String path = uri.startsWith("/") ? uri.substring(1) : uri;
        String[] parts = path.split("/");
        return parts.length > 1 ? parts[1] : path;
    }

    private String extractId(String uri) {
        if (uri == null) return null;
        String[] parts = uri.split("/");
        if (parts.length >= 4) {
            return parts[3];
        }
        return null;
    }
}
