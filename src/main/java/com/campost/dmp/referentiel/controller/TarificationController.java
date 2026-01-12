package com.campost.dmp.referentiel.controller;
import com.campost.dmp.facturation.repository.AvoirRepository;
import  com.campost.dmp.facturation.service.TarificationEngine;
import  com.campost.dmp.referentiel.entity.Tarification;
import  com.campost.dmp.referentiel.repository.TarificationRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/tarifications")
@RequiredArgsConstructor
public class TarificationController {

    private final TarificationRepository repository;
    private final TarificationEngine engine;

  /*public TarificationController(TarificationRepository repository,
                                  TarificationEngine engine) {
        this.repository = repository;
        this.engine = engine;
    }*/

    @GetMapping
    public List<Tarification> list(
            Authentication authentication) {
        return repository.findAll();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Tarification> get(@PathVariable Long id,
            Authentication authentication) {
        return repository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    
    @GetMapping("/{name}")
    public ResponseEntity<Tarification> get(@PathVariable String name,
            Authentication authentication) {
        return repository.findByName(name)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    
    
    @PostMapping("/create")
    public ResponseEntity<Tarification> create(
            @Valid @RequestBody Tarification payload,
            Authentication authentication
    ) {
        if (authentication == null) {
            throw new AccessDeniedException("Utilisateur non authentifié");
        }

        System.out.println("Utilisateur connecté : " + authentication.getName());
        System.out.println("Payload : " + payload);

        payload.setId(null);
        Tarification saved = repository.save(payload);
        return ResponseEntity.ok(saved);
    }



    @PutMapping("/{id}")
    public ResponseEntity<Tarification> update(@PathVariable Long id,
                                               @Valid @RequestBody Tarification payload) {
    	System.out.println("----------------------------------------------------");
    	
    	System.out.println(payload);
    	System.out.println("----------------------------------------------------");
        return repository.findById(id)
                .map(existing -> {
                    existing.setName(payload.getName());
                    existing.setAlgorithme(payload.getAlgorithme());
                    existing.setParametre(payload.getParametre());
                    return ResponseEntity.ok(repository.save(existing));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repository.deleteById(id);
        return ResponseEntity.noContent().build();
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

        Tarification tarification = repository.findById(modeleId).orElse(null);
        if (tarification == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", "TARIFICATION_INTROUVABLE"));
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
        String algorithme = tarification.getAlgorithme();
       // System.out.println("Algorithme = \n" + algorithme);

        BigDecimal prix = engine.executer(algorithme, params);

        System.out.println("Prix calculé = " + prix);

        return ResponseEntity.ok(prix);
    }

    
    
    
    
    
    
    
    
    
    
    
    
    
    
    
    
    
   /* @PostMapping("/test")
    public ResponseEntity<BigDecimal> test() {

        Map<String, Object> params = new HashMap<>();
        params.put("longueur", BigDecimal.valueOf(10));
        params.put("largeur", BigDecimal.valueOf(5));

        String algorithme = "2 * (longueur + largeur)";

        BigDecimal prix = engine.executer(algorithme, params);
        System.out.println(prix);
        return ResponseEntity.ok(prix);
    }*/


    
    
}
