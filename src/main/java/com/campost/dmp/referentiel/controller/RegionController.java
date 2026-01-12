package com.campost.dmp.referentiel.controller;
import com.campost.dmp.referentiel.entity.Region;
import com.campost.dmp.referentiel.interfaces.RegionService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/regions")
@RequiredArgsConstructor
public class RegionController {

    private final RegionService regionService;

    /* =======================
       CREATE
       ======================= */
    @PostMapping
    public ResponseEntity<Region> create(@RequestBody Region region) {
        Region saved = regionService.create(region);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /* =======================
       UPDATE
       ======================= */
    @PutMapping("/{id}")
    public ResponseEntity<Region> update(
            @PathVariable Long id,
            @RequestBody Region region
    ) {
        Region updated = regionService.update(id, region);
        return ResponseEntity.ok(updated);
    }

    /* =======================
       DELETE
       ======================= */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        regionService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /* =======================
       FIND BY ID
       ======================= */
    @GetMapping("/{id}")
    public ResponseEntity<Region> findById(@PathVariable Long id) {
        return ResponseEntity.ok(regionService.findById(id));
    }

    /* =======================
       FIND ALL (sans pagination)
       ======================= */
    @GetMapping
    public ResponseEntity<List<Region>> findAll() {
        return ResponseEntity.ok(regionService.findAll());
    }

    /* =======================
       FIND BY NAME
       ======================= */
    @GetMapping("/by-name/{name}")
    public ResponseEntity<Region> findByName(@PathVariable String name) {
        return regionService.findByName(name)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /* =======================
       FIND BY PAYS
       ======================= */
    @GetMapping("/by-pays/{paysId}")
    public ResponseEntity<List<Region>> findByPays(@PathVariable Long paysId) {
        return ResponseEntity.ok(regionService.findByPays(paysId));
    }
}
