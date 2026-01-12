package com.campost.dmp.referentiel.controller;


import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.entity.Subdivision;
import com.campost.dmp.referentiel.entity.Zone;
import com.campost.dmp.referentiel.repository.SubdivisionRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class SubdivisionQueryController {
    private final ZoneRepository zoneRepo;
    private final SubdivisionRepository subdivRepo;

    public SubdivisionQueryController(ZoneRepository zoneRepo, SubdivisionRepository subdivRepo) {
        this.zoneRepo = zoneRepo;
        this.subdivRepo = subdivRepo;
    }

    public static class SubdivisionView { public Long id; public String code; public String nom; public Integer niveau; public Long paysId; public String paysCode; }

    private SubdivisionView toView(Subdivision s) {
        SubdivisionView v = new SubdivisionView();
        v.id = s.getId();
        v.code = s.getCode();
        v.nom = s.getNom();
        v.niveau = s.getNiveau();
        if (s.getPays() != null) { v.paysId = s.getPays().getId(); v.paysCode = s.getPays().getCode(); }
        return v;
    }

    @GetMapping("/zones/{zoneId}/subdivisions")
    public ResponseEntity<List<SubdivisionView>> listByZone(@PathVariable Long zoneId,
                                                            @RequestParam(name = "leaf", required = false) Boolean leaf,
                                                            @RequestParam(name = "niveau", required = false) Integer niveau,
                                                            @RequestParam(name = "paysCode", required = false) String paysCode,
                                                            @RequestParam(name = "q", required = false) String q) {
        Optional<Zone> zOpt = zoneRepo.findById(zoneId);
        if (zOpt.isEmpty()) return ResponseEntity.status(404).build();
        Zone z = zOpt.get();
        // Collect pays IDs from the zone
        Set<Long> paysIds = z.getPays().stream().map(Pays::getId).collect(Collectors.toSet());
                if (paysCode != null && !paysCode.isBlank()) {
            paysIds = z.getPays().stream()
                .filter(p -> paysCode.equals(p.getCode()))
                .map(Pays::getId)
                .collect(Collectors.toSet());
        }
        List<Subdivision> result = new ArrayList<>();
        for (Long pid : paysIds) {
            List<Subdivision> list;
            if (niveau != null && q != null && !q.isBlank()) {
                // search by name or code at level
                Set<Subdivision> merged = new HashSet<>();
                merged.addAll(subdivRepo.findByPays_IdAndNiveauAndNomContainingIgnoreCase(pid, niveau, q));
                merged.addAll(subdivRepo.findByPays_IdAndNiveauAndCodeContainingIgnoreCase(pid, niveau, q));
                list = new ArrayList<>(merged);
            } else if (niveau != null) {
                list = subdivRepo.findByPays_IdAndNiveau(pid, niveau);
            } else if (q != null && !q.isBlank()) {
                list = subdivRepo.findByPays_IdAndNomContainingIgnoreCase(pid, q);
            } else {
                list = subdivRepo.findByPays_Id(pid);
            }
            result.addAll(list);
        }
        // If leaf requested, keep only subdivisions that are not parent of any other
        if (Boolean.TRUE.equals(leaf)) {
            Set<Long> parentIds = result.stream().map(Subdivision::getParent).filter(Objects::nonNull).map(Subdivision::getId).collect(Collectors.toSet());
            result = result.stream().filter(s -> !parentIds.contains(s.getId())).collect(Collectors.toList());
        }
        // Sort by name
        result.sort(Comparator.comparing(s -> s.getNom() == null ? "" : s.getNom(), Comparator.nullsLast(String::compareToIgnoreCase)));
        List<SubdivisionView> out = result.stream().map(this::toView).collect(Collectors.toList());
        return ResponseEntity.ok(out);
    }
}
