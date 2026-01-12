package com.campost.dmp.referentiel.controller;


import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.referentiel.repository.GroupeRepository;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/groups")
public class GroupsController {
    private final GroupeRepository repo;

    public GroupsController(GroupeRepository repo) { this.repo = repo; }

    @GetMapping
    public List<Groupe> list() { return repo.findAll(); }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody Groupe payload) {
        try {
            if (payload.getCode() == null || payload.getCode().isBlank()) return ResponseEntity.badRequest().body(Map.of("error","CODE_REQUIRED"));
            if (repo.existsByCode(payload.getCode())) return ResponseEntity.status(409).body(Map.of("error","CODE_EXISTS"));
            if (payload.getActive() == null) payload.setActive(Boolean.TRUE);
            return ResponseEntity.ok(repo.save(payload));
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(409).body(Map.of("error","CONSTRAINT_VIOLATION","message", ex.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody Groupe payload) {
        return repo.findById(id).map(g -> {
            if (payload.getCode() != null && !payload.getCode().equals(g.getCode()) && repo.existsByCode(payload.getCode())) {
                return ResponseEntity.status(409).body(Map.of("error","CODE_EXISTS"));
            }
            if (payload.getCode() != null) g.setCode(payload.getCode());
            if (payload.getLibelle() != null) g.setLibelle(payload.getLibelle());
            g.setDescription(payload.getDescription());
            if (payload.getActive() != null) g.setActive(payload.getActive());
            try {
                return ResponseEntity.ok(repo.save(g));
            } catch (DataIntegrityViolationException ex) {
                return ResponseEntity.status(409).body(Map.of("error","CONSTRAINT_VIOLATION","message", ex.getMessage()));
            }
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) return ResponseEntity.status(404).build();
        try {
            repo.deleteById(id);
            return ResponseEntity.noContent().build();
        } catch (DataIntegrityViolationException ex) {
            return ResponseEntity.status(409).body(Map.of("error","CONSTRAINT_VIOLATION","message", ex.getMessage()));
        }
    }
}
