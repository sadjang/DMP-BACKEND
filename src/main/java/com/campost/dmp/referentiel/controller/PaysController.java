package com.campost.dmp.referentiel.controller;


import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.repository.PaysRepository;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/pays")
public class PaysController {
    private final PaysRepository repo;

    public PaysController(PaysRepository repo) { this.repo = repo; }

    static class PaysView { public Long id; public String code; public String nom; }

    private PaysView toView(Pays p) { PaysView v = new PaysView(); v.id = p.getId(); v.code = p.getCode(); v.nom = p.getNom(); return v; }

    @GetMapping
    public List<PaysView> list(@RequestParam(name = "q", required = false) String q) {
        List<Pays> list = (q != null && !q.isBlank())
                ? repo.findByNomContainingIgnoreCaseOrCodeContainingIgnoreCase(q, q)
                : repo.findAll();
        return list.stream().map(this::toView).collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<PaysView> get(@PathVariable Long id) {
        return repo.findById(id).map(p -> ResponseEntity.ok(toView(p))).orElseGet(() -> ResponseEntity.status(404).build());
    }
}
