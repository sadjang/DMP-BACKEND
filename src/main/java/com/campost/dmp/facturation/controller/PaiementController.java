package com.campost.dmp.facturation.controller;


import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.facturation.entity.Paiement;
import com.campost.dmp.facturation.repository.ColisRepository;
import com.campost.dmp.facturation.repository.EnvoiRepository;
import com.campost.dmp.facturation.repository.PaiementRepository;
import com.campost.dmp.facturation.service.ParametreSystemeService;
import com.campost.dmp.facturation.service.PdfReceiptService;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/paiements")
@RequiredArgsConstructor
public class PaiementController {

    private final PaiementRepository repo;

   // public PaiementController(PaiementRepository repo) { this.repo = repo; }

    @GetMapping
    public List<Paiement> list() { return repo.findAll(); }

    @GetMapping("/by-facture/{factureId}")
    public List<Paiement> listByFacture(@PathVariable Long factureId) { return repo.findByFactureId(factureId); }

    @GetMapping("/{id}")
    public ResponseEntity<Paiement> get(@PathVariable Long id) { return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).build()); }

    @PostMapping
    public ResponseEntity<Paiement> create(@Valid @RequestBody Paiement payload) {
        if (payload.getId() != null) return ResponseEntity.badRequest().build();
        Paiement saved = repo.save(payload);
        return ResponseEntity.created(URI.create("/api/paiements/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Paiement> update(@PathVariable Long id, @Valid @RequestBody Paiement payload) {
        return repo.findById(id).map(existing -> {
            existing.setFactureId(payload.getFactureId());
            existing.setMode(payload.getMode());
            existing.setMontant(payload.getMontant());
            existing.setRefExterne(payload.getRefExterne());
            existing.setDatePaiement(payload.getDatePaiement());
            existing.setStatut(payload.getStatut());
            return ResponseEntity.ok(repo.save(existing));
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @PatchMapping("/{id}/valider")
    public ResponseEntity<Paiement> valider(@PathVariable Long id) {
        return repo.findById(id).map(p -> {
            p.setStatut(Paiement.Statut.VALIDE);
            return ResponseEntity.ok(repo.save(p));
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @PatchMapping("/{id}/rejeter")
    public ResponseEntity<Paiement> rejeter(@PathVariable Long id) {
        return repo.findById(id).map(p -> {
            p.setStatut(Paiement.Statut.REJETE);
            return ResponseEntity.ok(repo.save(p));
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
