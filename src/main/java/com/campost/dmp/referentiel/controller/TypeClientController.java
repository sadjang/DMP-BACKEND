package com.campost.dmp.referentiel.controller;


import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.TypeClient;
import com.campost.dmp.referentiel.repository.TypeClientRepository;
import com.campost.dmp.security.service.AuditLogService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/types-clients")
public class TypeClientController {

    private final TypeClientRepository repo;
    private final AuditLogService audit;

    public TypeClientController(TypeClientRepository repo, AuditLogService audit) {
        this.repo = repo;
        this.audit = audit;
    }

    @GetMapping
    public org.springframework.http.ResponseEntity<?> list() {
        try {
            java.util.List<TypeClient> all = repo.findAll();
            return org.springframework.http.ResponseEntity.ok(all);
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.status(500).body(java.util.Map.of(
                    "error","LIST_FAILED",
                    "type", e.getClass().getName(),
                    "message", String.valueOf(e.getMessage())
            ));
        }
    }

    @GetMapping("/{id}")
    public ResponseEntity<TypeClient> get(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).body(null));
    }

    @PostMapping
    public ResponseEntity<TypeClient> create(@Valid @RequestBody TypeClient payload) {
        if (payload.getId() != null) return ResponseEntity.badRequest().build();
        if (payload.getCode() == null) return ResponseEntity.badRequest().build();
        if (repo.existsByCode(payload.getCode())) return ResponseEntity.unprocessableEntity().build();
        TypeClient saved = repo.save(payload);
        audit.log("TYPE_CLIENT_CREATE","TypeClient", String.valueOf(saved.getId()), true, "INFO", null);
        return ResponseEntity.created(URI.create("/api/types-clients/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<TypeClient> update(@PathVariable Long id, @Valid @RequestBody TypeClient payload) {
        return repo.findById(id).map(existing -> {
            existing.setCode(payload.getCode());
            existing.setLibelle(payload.getLibelle());
            TypeClient saved = repo.save(existing);
            audit.log("TYPE_CLIENT_UPDATE","TypeClient", String.valueOf(saved.getId()), true, "INFO", null);
            return ResponseEntity.ok(saved);
        }).orElseGet(() -> ResponseEntity.status(404).body(null));
    }

   /* @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (repo.existsById(id)) {
            repo.deleteById(id);
            audit.log("TYPE_CLIENT_DELETE","TypeClient", String.valueOf(id), true, "WARN", null);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.<Void>notFound().build();
    }*/
}
