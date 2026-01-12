package com.campost.dmp.referentiel.controller;


import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.service.WorldImportService;

import java.util.Map;

@RestController
@RequestMapping("/api/import")
public class WorldImportController {
    private final WorldImportService service;

    public WorldImportController(WorldImportService service) { this.service = service; }

    @PostMapping("/world/sample")
    public ResponseEntity<Map<String, Object>> importSample() throws Exception {
        return ResponseEntity.ok(service.importFromClasspathSample());
    }

    @PostMapping("/world")
    public ResponseEntity<Map<String, Object>> importFromPath(@RequestParam("path") String path) throws Exception {
        return ResponseEntity.ok(service.importFromFilePath(path));
    }

    @PostMapping("/world/restcountries")
    public ResponseEntity<Map<String, Object>> importFromRestCountries() throws Exception {
        return ResponseEntity.ok(service.importFromRestCountries());
    }
}
