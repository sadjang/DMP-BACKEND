package com.campost.dmp.facturation.controller;



import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.facturation.entity.Avoir;
import com.campost.dmp.facturation.repository.AvoirRepository;
import com.campost.dmp.referentiel.repository.AppMenuRepository;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/avoirs")
@RequiredArgsConstructor
public class AvoirController {

    private final AvoirRepository repo;

   // public AvoirController(AvoirRepository repo) { this.repo = repo; }

    @GetMapping
    public List<Avoir> list() { return repo.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Avoir> get(@PathVariable Long id) { return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).build()); }

    @PostMapping
    public ResponseEntity<Avoir> create(@Valid @RequestBody Avoir payload) {
        if (payload.getId() != null) return ResponseEntity.badRequest().build();
        Avoir saved = repo.save(payload);
        return ResponseEntity.created(URI.create("/api/avoirs/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Avoir> update(@PathVariable Long id, @Valid @RequestBody Avoir payload) {
        return repo.findById(id).map(existing -> {
            existing.setNumero(payload.getNumero());
            existing.setFactureId(payload.getFactureId());
            existing.setMontant(payload.getMontant());
            existing.setMotif(payload.getMotif());
            existing.setDateAvoir(payload.getDateAvoir());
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
