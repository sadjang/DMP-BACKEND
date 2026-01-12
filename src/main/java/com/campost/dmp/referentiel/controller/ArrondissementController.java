package com.campost.dmp.referentiel.controller;


import com.campost.dmp.referentiel.entity.Arrondissement;
import com.campost.dmp.referentiel.interfaces.ArrondissementService;

import lombok.RequiredArgsConstructor;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/arrondissements")
@RequiredArgsConstructor
public class ArrondissementController {
	
    private final ArrondissementService arrondissementService;
    private static final Logger log =
            LoggerFactory.getLogger(ArrondissementController.class);
    /* =======================
       CREATE
       ======================= */
    @PostMapping
    public ResponseEntity<Arrondissement> create(
            @RequestBody Arrondissement arrondissement,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Arrondissement saved = arrondissementService.create(arrondissement);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    /* =======================
       UPDATE
       ======================= */
    @PutMapping("/{id}")
    public ResponseEntity<Arrondissement> update(
            @PathVariable Long id,
            @RequestBody Arrondissement arrondissement,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Arrondissement updated = arrondissementService.update(id, arrondissement);
        return ResponseEntity.ok(updated);
    }

    /* =======================
       DELETE
       ======================= */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        arrondissementService.delete(id);
        return ResponseEntity.noContent().build();
    }

    /* =======================
       READ
       ======================= */

    @GetMapping("/{id}")
    public ResponseEntity<Arrondissement> findById(
            @PathVariable Long id
    ) {
        return arrondissementService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<Arrondissement>> findAll(
            @RequestParam(name = "regionId", required = false) Long regionId
    ) {
        List<Arrondissement> result = (regionId != null)
                ? arrondissementService.findByRegionId(regionId)
                : arrondissementService.findAll();

        return ResponseEntity.ok(result);
    }

    /* =======================
       Utils
       ======================= */

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated();
    }
    @GetMapping("/bypays/{paysId}")
    public ResponseEntity<List<Arrondissement>> getByPays(
            @PathVariable Long paysId
    ) {

        List<Arrondissement> arrondissements =
                arrondissementService.getByPays(paysId);

        // 🔍 Affichage du résultat AVANT envoi au front-end
        log.info("Arrondissements trouvés pour paysId={} : {}", 
                 paysId, arrondissements);

        if (arrondissements.isEmpty()) {
            log.warn("Aucun arrondissement trouvé pour paysId={}", paysId);
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(arrondissements);
    }

    
}
