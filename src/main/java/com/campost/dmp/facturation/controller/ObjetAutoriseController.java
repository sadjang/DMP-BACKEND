package com.campost.dmp.facturation.controller;

import com.campost.dmp.facturation.entity.ObjetAutorise;
import com.campost.dmp.facturation.interfaces.ObjetAutoriseService;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/objet-autorises")
@RequiredArgsConstructor
public class ObjetAutoriseController {

    private final ObjetAutoriseService objetAutoriseService;

    /* =======================
       Création
       ======================= */
    @PostMapping("/create")
    public ResponseEntity<ObjetAutorise> create(
            @RequestBody ObjetAutorise objetAutorise
    ) {
        ObjetAutorise saved = objetAutoriseService.create(objetAutorise);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    /* =======================
       Mise à jour
       ======================= */
    @PutMapping("/{id}")
    public ResponseEntity<ObjetAutorise> update(
            @PathVariable Long id,
            @RequestBody ObjetAutorise objetAutorise
    ) {
        ObjetAutorise updated = objetAutoriseService.update(id, objetAutorise);
        return ResponseEntity.ok(updated);
    }

    /* =======================
       Récupération par ID
       ======================= */
    @GetMapping("/{id}")
    public ResponseEntity<ObjetAutorise> findById(@PathVariable Long id) {
        return objetAutoriseService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /* =======================
       Liste complète
       ======================= */
    @GetMapping
    public ResponseEntity<List<ObjetAutorise>> findAll() {
        return ResponseEntity.ok(objetAutoriseService.findAll());
    }

    /* =======================
       Recherche par nom
       ======================= */
    @GetMapping("/search")
    public ResponseEntity<List<ObjetAutorise>> search(
            @RequestParam(name = "q") String keyword
    ) {

        // 1. Affichage du mot-clé reçu
        System.out.println("Mot-clé de recherche : " + keyword);

        // 2. Appel du service pour récupérer la liste
        List<ObjetAutorise> resultats = objetAutoriseService.searchByName(keyword);

        // 3. Affichage du résultat côté backend
        System.out.println("Nombre de résultats trouvés : " + resultats.size());
        resultats.forEach(obj ->
                System.out.println("Objet trouvé : " + obj.getName())
        );

        // 4. Cas où aucun résultat n'est trouvé
        if (resultats.isEmpty()) {
            return ResponseEntity.noContent().build();
        }

        // 5. Retour de la réponse vers le front-end
        return ResponseEntity.ok(resultats);
    }


    /* =======================
       Suppression
       ======================= */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        objetAutoriseService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
