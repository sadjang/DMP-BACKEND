package com.campost.dmp.facturation.controller;
import com.campost.dmp.facturation.entity.TypeEnvoie;
import com.campost.dmp.facturation.interfaces.TypeEnvoieService;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/type-envoies")
@RequiredArgsConstructor
public class TypeEnvoieController {

    private final TypeEnvoieService typeEnvoieService;

    /* ==========================
       CREATE
       ========================== */
    @PostMapping("/create")
    public ResponseEntity<TypeEnvoie> create(@RequestBody TypeEnvoie typeEnvoie) {
        TypeEnvoie saved = typeEnvoieService.create(typeEnvoie);
        return new ResponseEntity<>(saved, HttpStatus.CREATED);
    }

    /* ==========================
       UPDATE
       ========================== */
    @PutMapping("/{id}")
    public ResponseEntity<TypeEnvoie> update(
            @PathVariable Long id,
            @RequestBody TypeEnvoie typeEnvoie
    ) {
        TypeEnvoie updated = typeEnvoieService.update(id, typeEnvoie);
        return ResponseEntity.ok(updated);
    }

    /* ==========================
       FIND BY ID
       ========================== */
    @GetMapping("/{id}")
    public ResponseEntity<TypeEnvoie> findById(@PathVariable Long id) {
        return typeEnvoieService.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /* ==========================
       FIND BY CODE
       ========================== */
    @GetMapping("/by-code/{code}")
    public ResponseEntity<TypeEnvoie> findByCode(@PathVariable String code) {
        return typeEnvoieService.findByCode(code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /* ==========================
       FIND ALL (PAGINATION)
       ========================== */
    @GetMapping
    public ResponseEntity<List<TypeEnvoie>> findAll() {
        List<TypeEnvoie> result = typeEnvoieService.findAll();
        return ResponseEntity.ok(result);
    }


    /* ==========================
       DELETE
       ========================== */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        typeEnvoieService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
