package com.campost.dmp.referentiel.controller;


import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.TarifContrat;
import com.campost.dmp.referentiel.repository.TarifContratRepository;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.math.BigDecimal;

@RestController
@RequestMapping("/api/tarifs")
public class TarifContratController {

    private final TarifContratRepository repo;

    public TarifContratController(TarifContratRepository repo) { this.repo = repo; }

    @GetMapping
    public List<TarifContrat> list() { return repo.findAll(); }

    @GetMapping("/page")
    public Page<TarifContrat> page(@RequestParam(name = "inf", required = false) BigDecimal inf,
                                   @RequestParam(name = "sup", required = false) BigDecimal sup,
                                   Pageable pageable) {
        return repo.findAllFiltered(inf, sup, pageable);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TarifContrat> get(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody TarifContrat payload) {
        if (payload.getId() != null) return ResponseEntity.badRequest().build();
        if (payload.getPoids_inf() == null || payload.getPoids_sup() == null || payload.getPoids_sup().compareTo(payload.getPoids_inf()) <= 0)
            return ResponseEntity.unprocessableEntity().build();
        // Default null zone prices to ZERO
        if (payload.getZ1() == null) payload.setZ1(java.math.BigDecimal.ZERO);
        if (payload.getZ2() == null) payload.setZ2(java.math.BigDecimal.ZERO);
        if (payload.getZ3() == null) payload.setZ3(java.math.BigDecimal.ZERO);
        if (payload.getZ4() == null) payload.setZ4(java.math.BigDecimal.ZERO);
        if (payload.getZ5() == null) payload.setZ5(java.math.BigDecimal.ZERO);
        if (payload.getZ6() == null) payload.setZ6(java.math.BigDecimal.ZERO);
        if (payload.getZ7() == null) payload.setZ7(java.math.BigDecimal.ZERO);
        // At least one price must be > 0
        boolean anyPositive = payload.getZ1().signum() > 0 || payload.getZ2().signum() > 0 || payload.getZ3().signum() > 0 ||
                payload.getZ4().signum() > 0 || payload.getZ5().signum() > 0 || payload.getZ6().signum() > 0 || payload.getZ7().signum() > 0;
        if (!anyPositive) return ResponseEntity.unprocessableEntity().body(java.util.Map.of("error", "NO_ZONE_PRICE"));
        // Prevent overlapping intervals
        List<TarifContrat> overlaps = repo.findOverlap(payload.getPoids_inf(), payload.getPoids_sup());
        if (!overlaps.isEmpty()) return ResponseEntity.status(409).body(java.util.Map.of("error", "OVERLAP", "count", overlaps.size()));
        try {
            TarifContrat saved = repo.save(payload);
            return ResponseEntity.created(URI.create("/api/tarifs/" + saved.getId())).body(saved);
        } catch (Exception ex) {
            return ResponseEntity.status(500).body(java.util.Map.of("error", "SAVE_FAILED", "message", ex.getMessage()));
        }
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @Valid @RequestBody TarifContrat payload) {
        return repo.findById(id).map(existing -> {
            existing.setPoids_inf(payload.getPoids_inf());
            existing.setPoids_sup(payload.getPoids_sup());
            existing.setZ1(payload.getZ1() == null ? java.math.BigDecimal.ZERO : payload.getZ1());
            existing.setZ2(payload.getZ2() == null ? java.math.BigDecimal.ZERO : payload.getZ2());
            existing.setZ3(payload.getZ3() == null ? java.math.BigDecimal.ZERO : payload.getZ3());
            existing.setZ4(payload.getZ4() == null ? java.math.BigDecimal.ZERO : payload.getZ4());
            existing.setZ5(payload.getZ5() == null ? java.math.BigDecimal.ZERO : payload.getZ5());
            existing.setZ6(payload.getZ6() == null ? java.math.BigDecimal.ZERO : payload.getZ6());
            existing.setZ7(payload.getZ7() == null ? java.math.BigDecimal.ZERO : payload.getZ7());
            if (existing.getPoids_inf() == null || existing.getPoids_sup() == null || existing.getPoids_sup().compareTo(existing.getPoids_inf()) <= 0)
                return ResponseEntity.unprocessableEntity().build();
            boolean anyPositive = existing.getZ1().signum() > 0 || existing.getZ2().signum() > 0 || existing.getZ3().signum() > 0 ||
                    existing.getZ4().signum() > 0 || existing.getZ5().signum() > 0 || existing.getZ6().signum() > 0 || existing.getZ7().signum() > 0;
            if (!anyPositive) return ResponseEntity.unprocessableEntity().body(java.util.Map.of("error", "NO_ZONE_PRICE"));
            // Prevent overlapping except self
            List<TarifContrat> overlaps = repo.findOverlap(existing.getPoids_inf(), existing.getPoids_sup());
            overlaps.removeIf(t -> t.getId().equals(existing.getId()));
            if (!overlaps.isEmpty()) return ResponseEntity.status(409).body(java.util.Map.of("error", "OVERLAP", "count", overlaps.size()));
            try {
                return ResponseEntity.ok(repo.save(existing));
            } catch (Exception ex) {
                return ResponseEntity.status(500).body(java.util.Map.of("error", "SAVE_FAILED", "message", ex.getMessage()));
            }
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

    // Calcul du tarif selon poids et zone (1..7)
    @GetMapping("/calcule")
    public ResponseEntity<Map<String, Object>> calcule(@RequestParam("poids") double poids,
                                                       @RequestParam("zone") int zone) {
        if (zone < 1 || zone > 7) return ResponseEntity.badRequest().build();
        return repo.findBracket(poids)
                .map(t -> {
                    BigDecimal prix;
                    switch (zone) {
                        case 1 -> prix = t.getZ1();
                        case 2 -> prix = t.getZ2();
                        case 3 -> prix = t.getZ3();
                        case 4 -> prix = t.getZ4();
                        case 5 -> prix = t.getZ5();
                        case 6 -> prix = t.getZ6();
                        case 7 -> prix = t.getZ7();
                        default -> prix = BigDecimal.ZERO;
                    }
                    return ResponseEntity.ok(Map.of(
                            "poids", poids,
                            "zone", zone,
                            "prix", prix,
                            "tranche", Map.of("poids_inf", t.getPoids_inf(), "poids_sup", t.getPoids_sup())
                    ));
                })
                .orElseGet(() -> ResponseEntity.status(404).build());
    }

    // Recherche par intervalle (tranches qui se superposent à [inf, sup])
    @GetMapping("/interval")
    public ResponseEntity<List<TarifContrat>> searchInterval(@RequestParam("inf") BigDecimal inf,
                                                             @RequestParam("sup") BigDecimal sup) {
        if (inf == null || sup == null || sup.compareTo(inf) <= 0) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(repo.findOverlap(inf, sup));
    }
}
