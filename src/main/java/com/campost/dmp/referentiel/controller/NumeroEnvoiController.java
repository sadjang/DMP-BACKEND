package com.campost.dmp.referentiel.controller;
import com.campost.dmp.facturation.service.NumeroEnvoiService;
import com.campost.dmp.facturation.service.TarificationEngine;
import com.campost.dmp.referentiel.entity.NumeroEnvoi;
import com.campost.dmp.referentiel.entity.Tarification;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/numero-envois")
@RequiredArgsConstructor
public class NumeroEnvoiController {

    private final NumeroEnvoiService numeroEnvoieservice;

    /* ===================== CRUD ===================== */

    @PostMapping
    public ResponseEntity<NumeroEnvoi> create(
            @RequestBody NumeroEnvoi numeroEnvoi,
            Authentication authentication
    ) {
    	
    	
        NumeroEnvoi saved = numeroEnvoieservice.create(numeroEnvoi);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @GetMapping
    public ResponseEntity<List<NumeroEnvoi>> findAll() {
        return ResponseEntity.ok(numeroEnvoieservice.findAll());
    }

    /*@GetMapping("/actifs")
    public ResponseEntity<List<NumeroEnvoi>> findActifs() {
        return ResponseEntity.ok(service.findActifs());
    }*/

    @GetMapping("/{id}")
    public ResponseEntity<NumeroEnvoi> findById(@PathVariable Long id) {
        return numeroEnvoieservice.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/name/{name}")
    public ResponseEntity<NumeroEnvoi> findByName(@PathVariable String name) {
        return numeroEnvoieservice.findByName(name)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<NumeroEnvoi> update(
            @PathVariable Long id,
            @RequestBody NumeroEnvoi numeroEnvoi
    ) {
        NumeroEnvoi updated = numeroEnvoieservice.update(id, numeroEnvoi);
        return ResponseEntity.ok(updated);
    }

    /**
     * Activation / désactivation (un seul endpoint)
     */
    @PatchMapping("/{id}/actif")
    public ResponseEntity<NumeroEnvoi> setActif(
            @PathVariable Long id,
            @RequestParam boolean actif
    ) {
        NumeroEnvoi updated = numeroEnvoieservice.setActif(id, actif);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        numeroEnvoieservice.delete(id);
        return ResponseEntity.noContent().build();
    }

    /* ===================== GROOVY ===================== */

    /**
     * Exécuter un algorithme Groovy stocké en base
     */
    @PostMapping("/{id}/executer")
    public ResponseEntity<String> executer(
            @PathVariable Long id,
            @RequestBody(required = false) Map<String, Object> params
    ) {
        NumeroEnvoi numeroEnvoi = numeroEnvoieservice.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("NumeroEnvoi introuvable : id=" + id)
                );

        String result = numeroEnvoieservice.executer(
                numeroEnvoi.getAlgorithme(),
                params
        );

        return ResponseEntity.ok(result);
    } 
    
    
    /**
     * Endpoint simple de test d'un modèle de tarification.
     * Body attendu : { "id": 1, "params": { ... } }
     */
 
    private Object normalizeValue(Object value) {

        if (value == null) return null;

        if (value instanceof BigDecimal) {
            return value;
        }

        if (value instanceof Number) {
            return new BigDecimal(value.toString());
        }

        return value;
    }
    @PostMapping("/test")
    public ResponseEntity<?> test(@RequestBody Map<String, Object> body) {

        /* =======================
           1. Vérification modeleId
           ======================= */
        Object modeleIdVal = body.get("modeleId");
        if (modeleIdVal == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "MODELE_ID_OBLIGATOIRE"));
        }

        Long modeleId;
        try {
            modeleId = Long.valueOf(modeleIdVal.toString());
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", "MODELE_ID_INVALIDE"));
        }

        NumeroEnvoi umeroEnvoie = numeroEnvoieservice.findById(modeleId).orElse(null);
        if (umeroEnvoie == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "umeroEnvoie_INTROUVABLE"));
        }

        /* =======================
           2. Aplatissement générique
           ======================= */
        Map<String, Object> params = new HashMap<>();

        body.forEach((key, value) -> {

            // ❌ on ignore modeleId (technique, pas métier)
            if ("modeleId".equals(key)) {
                return;
            }

            // ✅ si c’est une map → on l’éclate
            if (value instanceof Map<?, ?> mapVal) {

                mapVal.forEach((k, v) ->
                        params.put(
                                k.toString(),
                                normalizeValue(v)
                        )
                );

            } else {
                // ✅ valeur simple
                params.put(key, normalizeValue(value));
            }
        });

        /* =======================
           3. Logs de contrôle
           ======================= */
        System.out.println("Paramètres injectés dans l’algorithme :");
        System.out.println("---------------------------------------------------------");
        params.forEach((k, v) ->
                System.out.println(
                        k + " = " + v + " (" +
                        (v != null ? v.getClass().getSimpleName() : "null") + ")"
                )
        );
        System.out.println("---------------------------------------------------------");

        /* =======================
           4. Exécution algorithme
           ======================= */
        String algorithme = umeroEnvoie.getAlgorithme();
       // System.out.println("Algorithme = \n" + algorithme);

        String prix = numeroEnvoieservice.executer(algorithme, params);

        System.out.println("Prix calculé = " + prix);

        return ResponseEntity.ok(prix);
    }

    
    
    
    
    
}


