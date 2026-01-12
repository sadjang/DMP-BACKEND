package com.campost.dmp.referentiel.controller;



import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.TarifZone;
import com.campost.dmp.referentiel.repository.TarifZoneRepository;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tarif-zone")
public class TarifZoneController {

    private final TarifZoneRepository repo;

    public TarifZoneController(TarifZoneRepository repo) { this.repo = repo; }

    @GetMapping
    public List<TarifZone> list(@RequestParam(name = "zoneId", required = false) Long zoneId) {
        if (zoneId != null) return repo.findByZoneId(zoneId);
        return repo.findAll();
    }

    @GetMapping("/page")
    public Page<TarifZone> page(@RequestParam(name = "zoneId", required = false) Long zoneId,
                                Pageable pageable) {
        if (zoneId != null) {
            // simple pagination by filtering in memory is inefficient; better add query if needed
            // but for now, fetch all of zone and let pageable slice (could be optimized later)
            var list = repo.findByZoneId(zoneId);
            return new org.springframework.data.domain.PageImpl<>(list, pageable, list.size());
        }
        return repo.findAll(pageable);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TarifZone> get(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody TarifZone payload) {
        if (payload.getId() != null) return ResponseEntity.badRequest().build();
        if (payload.getZoneId() == null) return ResponseEntity.unprocessableEntity().body(Map.of("error", "ZONE_REQUIRED"));
        if (!validBounds(payload.getPoidsInf(), payload.getPoidsSup())) return ResponseEntity.unprocessableEntity().body(Map.of("error", "INVALID_BOUNDS"));
        if (payload.getPrix() == null || payload.getPrix().signum() <= 0) return ResponseEntity.unprocessableEntity().body(Map.of("error", "PRICE_REQUIRED"));
        // Prevent overlaps within the same zone
        List<TarifZone> overlaps = repo.findOverlap(payload.getZoneId(), payload.getPoidsInf(), payload.getPoidsSup());
        if (!overlaps.isEmpty()) return ResponseEntity.status(409).body(Map.of("error", "OVERLAP", "count", overlaps.size()));
        try {
            TarifZone saved = repo.save(payload);
            return ResponseEntity.created(URI.create("/api/tarif-zone/" + saved.getId())).body(saved);
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(Map.of("error", "SAVE_FAILED", "message", ex.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @Valid @RequestBody TarifZone payload) {
        return repo.findById(id).map(existing -> {
            if (payload.getZoneId() == null) return ResponseEntity.unprocessableEntity().body(Map.of("error", "ZONE_REQUIRED"));
            existing.setZoneId(payload.getZoneId());
            existing.setPoidsInf(payload.getPoidsInf());
            existing.setPoidsSup(payload.getPoidsSup());
            existing.setPrix(payload.getPrix());
            if (!validBounds(existing.getPoidsInf(), existing.getPoidsSup())) return ResponseEntity.unprocessableEntity().body(Map.of("error", "INVALID_BOUNDS"));
            if (existing.getPrix() == null || existing.getPrix().signum() <= 0) return ResponseEntity.unprocessableEntity().body(Map.of("error", "PRICE_REQUIRED"));
            List<TarifZone> overlaps = repo.findOverlap(existing.getZoneId(), existing.getPoidsInf(), existing.getPoidsSup());
            overlaps.removeIf(t -> t.getId().equals(existing.getId()));
            if (!overlaps.isEmpty()) return ResponseEntity.status(409).body(Map.of("error", "OVERLAP", "count", overlaps.size()));
            try {
                return ResponseEntity.ok(repo.save(existing));
            } catch (Exception ex) {
                return ResponseEntity.status(500).body(Map.of("error", "SAVE_FAILED", "message", ex.getMessage()));
            }
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (repo.existsById(id)) {
            repo.deleteById(id);
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    private boolean validBounds(BigDecimal inf, BigDecimal sup) {
        return inf != null && sup != null && sup.compareTo(inf) > 0;
    }
}
