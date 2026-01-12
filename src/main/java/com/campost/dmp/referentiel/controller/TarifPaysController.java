package com.campost.dmp.referentiel.controller;



import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.TarifPays;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.TarifPaysRepository;

import java.math.BigDecimal;
import java.net.URI;
import java.util.*;

@RestController
@RequestMapping("/api/tarifs-pays")
public class TarifPaysController {

    private final TarifPaysRepository repo;
    private final PaysRepository paysRepo;

    public TarifPaysController(TarifPaysRepository repo, PaysRepository paysRepo) {
        this.repo = repo; this.paysRepo = paysRepo;
    }

    @GetMapping
    public List<TarifPays> list(@RequestParam(name = "paysId", required = false) Long paysId) {
        if (paysId != null) return repo.findByPays_Id(paysId);
        return repo.findAll();
    }

    @GetMapping("/page")
    public Page<TarifPays> page(@RequestParam(name = "paysId", required = false) Long paysId,
                                @RequestParam(name = "inf", required = false) BigDecimal inf,
                                @RequestParam(name = "sup", required = false) BigDecimal sup,
                                Pageable pageable) {
        return repo.findAllFiltered(paysId, inf, sup, pageable);
    }

    @GetMapping("/{id}")
    public ResponseEntity<TarifPays> get(@PathVariable Long id) {
        return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).build());
    }

    public static class TarifPaysPayload {
        public Long paysId; public BigDecimal poidsInf; public BigDecimal poidsSup; public BigDecimal prix;
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody TarifPaysPayload body) {
        if (body == null || body.paysId == null || body.prix == null || body.poidsInf == null || body.poidsSup == null)
            return ResponseEntity.unprocessableEntity().build();
        if (body.poidsSup.compareTo(body.poidsInf) <= 0) return ResponseEntity.unprocessableEntity().build();
        var pays = paysRepo.findById(body.paysId);
        if (pays.isEmpty()) return ResponseEntity.status(404).body(Map.of("error", "PAYS_NOT_FOUND"));
        var overlaps = repo.findOverlap(body.paysId, body.poidsInf, body.poidsSup);
        if (!overlaps.isEmpty()) return ResponseEntity.status(409).body(Map.of("error", "OVERLAP", "count", overlaps.size()));
        TarifPays t = TarifPays.builder()
                .pays(pays.get())
                .poidsInf(body.poidsInf)
                .poidsSup(body.poidsSup)
                .prix(body.prix)
                .build();
        TarifPays saved = repo.save(t);
        return ResponseEntity.created(URI.create("/api/tarifs-pays/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> update(@PathVariable Long id, @RequestBody TarifPaysPayload body) {
        return repo.findById(id).map(existing -> {
            if (body == null || body.poidsInf == null || body.poidsSup == null || body.prix == null)
                return ResponseEntity.unprocessableEntity().build();
            if (body.poidsSup.compareTo(body.poidsInf) <= 0) return ResponseEntity.unprocessableEntity().build();
            Long paysId = existing.getPays() != null ? existing.getPays().getId() : null;
            if (paysId == null) return ResponseEntity.status(400).body(Map.of("error", "PAYS_REQUIRED"));
            var overlaps = repo.findOverlap(paysId, body.poidsInf, body.poidsSup);
            overlaps.removeIf(tp -> Objects.equals(tp.getId(), existing.getId()));
            if (!overlaps.isEmpty()) return ResponseEntity.status(409).body(Map.of("error", "OVERLAP", "count", overlaps.size()));
            existing.setPoidsInf(body.poidsInf);
            existing.setPoidsSup(body.poidsSup);
            existing.setPrix(body.prix);
            return ResponseEntity.ok(repo.save(existing));
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (repo.existsById(id)) { repo.deleteById(id); return ResponseEntity.noContent().build(); }
        return ResponseEntity.notFound().build();
    }

    @GetMapping("/interval")
    public ResponseEntity<List<TarifPays>> searchInterval(@RequestParam("paysId") Long paysId,
                                                          @RequestParam("inf") BigDecimal inf,
                                                          @RequestParam("sup") BigDecimal sup) {
        if (paysId == null || inf == null || sup == null) return ResponseEntity.badRequest().build();
        return ResponseEntity.ok(repo.findOverlap(paysId, inf, sup));
    }

    @GetMapping("/bracket")
    public ResponseEntity<?> bracket(@RequestParam("paysId") Long paysId, @RequestParam("poids") BigDecimal poids) {
        if (paysId == null || poids == null) return ResponseEntity.badRequest().build();
        var list = repo.findBracket(paysId, poids);
        if (list.isEmpty()) return ResponseEntity.status(404).build();
        TarifPays t = list.get(0);
        return ResponseEntity.ok(Map.of(
                "paysId", paysId,
                "poids", poids,
                "prix", t.getPrix(),
                "tranche", Map.of("poids_inf", t.getPoidsInf(), "poids_sup", t.getPoidsSup())
        ));
    }
}
