package com.campost.dmp.security.controller;


import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.campost.dmp.security.entity.AuditLog;
import com.campost.dmp.security.repository.AuditLogRepository;
import com.campost.dmp.security.service.PermissionService;

@RestController
@RequestMapping("/api/audit-logs")
public class AuditLogControllerd {
    private final AuditLogRepository repo;
    private final PermissionService perms;

    public AuditLogControllerd(AuditLogRepository repo, PermissionService perms) {
        this.repo = repo;
        this.perms = perms;
    }

    @GetMapping
    public ResponseEntity<Page<AuditLog>> list(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String q
    ) {
        if (!perms.canView("JOURNAL")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        Pageable pageable = PageRequest.of(page, Math.min(Math.max(size, 1), 200), Sort.by(Sort.Direction.DESC, "ts"));
        String qq = (q != null) ? q.toLowerCase() : null;
        Page<AuditLog> result = (qq != null && !qq.isBlank()) ? repo.search(qq, pageable) : repo.findAll(pageable);
        return ResponseEntity.ok(result);
    }

    @GetMapping(value = "/export", produces = "text/csv")
    public ResponseEntity<String> exportCsv() {
        if (!perms.canView("JOURNAL")) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        var logs = repo.findAll(Sort.by(Sort.Direction.DESC, "ts"));
        StringBuilder sb = new StringBuilder();
        sb.append("ts,username,action,entity,entityId,outcome,severity,ip,userAgent,agence\n");
        for (AuditLog l : logs) {
            sb.append(csv(l.getTs() != null ? l.getTs().toString() : null)).append(',')
              .append(csv(l.getUsername())).append(',')
              .append(csv(l.getAction())).append(',')
              .append(csv(l.getEntity())).append(',')
              .append(csv(l.getEntityId())).append(',')
              .append(csv(l.getOutcome())).append(',')
              .append(csv(l.getSeverity())).append(',')
              .append(csv(l.getIp())).append(',')
              .append(csv(l.getUserAgent())).append(',')
              .append(csv(l.getAgence())).append('\n');
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.valueOf("text/csv"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"audit-logs.csv\"");
        return new ResponseEntity<>(sb.toString(), headers, HttpStatus.OK);
    }

    private String csv(String v) {
        if (v == null) return "";
        String s = v.replace("\"", "\"\"");
        return '"' + s + '"';
    }
}
