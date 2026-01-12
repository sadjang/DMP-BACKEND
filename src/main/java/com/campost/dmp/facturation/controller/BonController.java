package com.campost.dmp.facturation.controller;



import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.facturation.entity.BonPriseEnCharge;
import com.campost.dmp.facturation.repository.BonPriseEnChargeRepository;
import com.campost.dmp.facturation.service.FacturationService;
import com.campost.dmp.referentiel.repository.AppMenuRepository;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/bons")
@RequiredArgsConstructor
public class BonController {

    private final BonPriseEnChargeRepository repo;
    private final FacturationService service;

 /*   public BonController(BonPriseEnChargeRepository repo, FacturationService service) {
        this.repo = repo;
        this.service = service;
    }*/

    @GetMapping
    public List<BonPriseEnCharge> list() { return repo.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<BonPriseEnCharge> get(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @PostMapping
    public ResponseEntity<BonPriseEnCharge> create(@Valid @RequestBody BonPriseEnCharge payload) {
        if (payload.getId() != null) return ResponseEntity.badRequest().build();
        BonPriseEnCharge saved = repo.save(payload);
        return ResponseEntity.created(URI.create("/api/bons/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BonPriseEnCharge> update(@PathVariable Long id, @Valid @RequestBody BonPriseEnCharge payload) {
        return repo.findById(id).map(existing -> {
            existing.setReference(payload.getReference());
            existing.setClientId(payload.getClientId());
            existing.setAgenceId(payload.getAgenceId());
            existing.setDestinationZone(payload.getDestinationZone());
            existing.setStatut(payload.getStatut());
            existing.getLignes().clear();
            if (payload.getLignes() != null) {
                payload.getLignes().forEach(l -> { l.setBon(existing); existing.getLignes().add(l); });
            }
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

    @PostMapping("/{id}/generer-facture")
    public ResponseEntity<?> genererFacture(@PathVariable Long id) {
        try {
            var facture = service.genererFactureDepuisBon(id);
            return ResponseEntity.ok(facture);
        } catch (IllegalStateException ise) {
            return ResponseEntity.unprocessableEntity().body(ise.getMessage());
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Erreur: " + e.getMessage());
        }
    }
}
