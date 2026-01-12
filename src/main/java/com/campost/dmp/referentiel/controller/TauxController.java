package com.campost.dmp.referentiel.controller;


import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.Taux;
import com.campost.dmp.referentiel.repository.TauxRepository;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/taux")
public class TauxController {

    private final TauxRepository repo;

    public TauxController(TauxRepository repo) { this.repo = repo; }

    @GetMapping
    public List<Taux> list() { return repo.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Taux> get(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @PostMapping
    public ResponseEntity<Taux> create(@Valid @RequestBody Taux payload) {
        if (payload.getId() != null) return ResponseEntity.badRequest().build();
        Taux saved = repo.save(payload);
        return ResponseEntity.created(URI.create("/api/taux/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Taux> update(@PathVariable Long id, @Valid @RequestBody Taux payload) {
        return repo.findById(id).map(existing -> {
            existing.setLibelle(payload.getLibelle());
            existing.setValeur(payload.getValeur());
            existing.setActif(payload.getActif());
            return ResponseEntity.ok(repo.save(existing));
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (repo.existsById(id)) {
            repo.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.<Void>notFound().build();
    }
}
