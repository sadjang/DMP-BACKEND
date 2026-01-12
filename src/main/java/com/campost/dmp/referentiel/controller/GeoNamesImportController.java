package com.campost.dmp.referentiel.controller;



import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.entity.Zone;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;
import com.campost.dmp.referentiel.service.WorldImportService;

import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/import/geonames")
public class GeoNamesImportController {
    private final WorldImportService importService;
    private final ZoneRepository zoneRepo;
    private final PaysRepository paysRepo;

    public GeoNamesImportController(WorldImportService importService, ZoneRepository zoneRepo, PaysRepository paysRepo) {
        this.importService = importService;
        this.zoneRepo = zoneRepo;
        this.paysRepo = paysRepo;
    }

    // Import subdivisions for explicit ISO2 list (e.g., CM,FR)
    @PostMapping("/subdivisions")
    public ResponseEntity<Map<String, Object>> importForCountries(@RequestParam(name = "pays") String paysCsv) throws Exception {
        List<String> iso2 = Arrays.stream(paysCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(String::toUpperCase)
                .collect(Collectors.toList());
        try {
            Map<String, Object> out = importService.importGeoNamesSubdivisionsForIso2List(iso2);
            return ResponseEntity.ok(out);
        } catch (Exception ex) {
            Map<String, Object> err = new java.util.HashMap<>();
            err.put("error", ex.getClass().getSimpleName());
            err.put("message", ex.getMessage());
            return ResponseEntity.status(500).body(err);
        }
    }

    // Import subdivisions for all countries present in the given zone IDs
    @PostMapping("/subdivisions/zones")
    public ResponseEntity<Map<String, Object>> importForZones(@RequestParam(name = "zoneIds") String zoneIdsCsv) throws Exception {
        List<Long> zoneIds = Arrays.stream(zoneIdsCsv.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(Long::valueOf)
                .collect(Collectors.toList());
        Set<String> iso2 = new HashSet<>();
        for (Long zid : zoneIds) {
            Optional<Zone> z = zoneRepo.findById(zid);
            if (z.isPresent()) {
                iso2.addAll(z.get().getPays().stream().map(Pays::getCode).collect(Collectors.toSet()));
            }
        }
        Map<String, Object> out = importService.importGeoNamesSubdivisionsForIso2List(new ArrayList<>(iso2));
        out.put("zones", zoneIds);
        out.put("countries", iso2);
        return ResponseEntity.ok(out);
    }

    // Import subdivisions for ALL countries present in DB
    @PostMapping("/subdivisions/all")
    public ResponseEntity<Map<String, Object>> importForAllCountries() throws Exception {
        List<String> iso2 = paysRepo.findAll().stream()
                .map(Pays::getCode)
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .map(String::toUpperCase)
                .distinct()
                .collect(Collectors.toList());
        Map<String, Object> out = importService.importGeoNamesSubdivisionsForIso2List(iso2);
        out.put("countries", iso2);
        return ResponseEntity.ok(out);
    }

    // Import all countries from RestCountries API
    @PostMapping("/countries")
    @org.springframework.transaction.annotation.Transactional
    public ResponseEntity<Map<String, Object>> importAllCountries() throws Exception {
        Map<String, Object> out = importService.importFromRestCountries();
        return ResponseEntity.ok(out);
    }
}
