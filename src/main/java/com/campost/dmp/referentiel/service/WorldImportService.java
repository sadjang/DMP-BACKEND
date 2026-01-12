package com.campost.dmp.referentiel.service;


import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.entity.Subdivision;
import com.campost.dmp.referentiel.repository.AppMenuRepository;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.SubdivisionRepository;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

import org.springframework.core.io.ClassPathResource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;


import java.io.File;
import java.io.InputStream;
import java.util.*;

@Service
@RequiredArgsConstructor
public class WorldImportService {
    private final ObjectMapper objectMapper;
    private final PaysRepository paysRepository;
    private final SubdivisionRepository subdivisionRepository;
    @Value("${geonames.username:}")
    private String geonamesUsername;
/*
    public WorldImportService(ObjectMapper objectMapper, PaysRepository paysRepository, SubdivisionRepository subdivisionRepository) {
        this.objectMapper = objectMapper;
        this.paysRepository = paysRepository;
        this.subdivisionRepository = subdivisionRepository;
    }*/

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class ImportModel {
        public List<Country> countries;
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Country {
        public String code;
        public String name;
        public List<Level> levels;
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Level {
        public Integer level;
        public List<Item> items;
    }
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Item {
        public String code;
        public String name;
        public String parent; // optional parent code
    }

    @Transactional
    public Map<String, Object> importFromClasspathSample() throws Exception {
        ClassPathResource cpr = new ClassPathResource("data/world_countries_admin.sample.json");
        try (InputStream is = cpr.getInputStream()) {
            return doImport(is);
        }
    }

    @Transactional
    public Map<String, Object> importFromFilePath(String path) throws Exception {
        try (InputStream is = new java.io.FileInputStream(new File(path))) {
            return doImport(is);
        }
    }

    private Map<String, Object> doImport(InputStream is) throws Exception {
        ImportModel model = objectMapper.readValue(is, ImportModel.class);
        int paysUpserts = 0;
        int subdivUpserts = 0;

        if (model.countries != null) {
            for (Country c : model.countries) {
                if (c.code == null || c.name == null) continue;
                // upsert pays by code
                Pays pays = paysRepository.findByCode(c.code).orElseGet(() -> Pays.builder().code(c.code).nom(c.name).build());
                pays.setNom(c.name);
                pays = paysRepository.save(pays);
                paysUpserts++;
                final Long paysId = pays.getId();
                final Pays paysRef = pays;

                // prepare a lookup by code -> Subdivision for parents
                Map<String, Subdivision> createdByCode = new HashMap<>();

                if (c.levels != null) {
                    // sort levels ascending to ensure parents are created first
                    c.levels.sort(Comparator.comparingInt(l -> l.level != null ? l.level : 0));
                    for (Level level : c.levels) {
                        int lvl = level.level != null ? level.level : 1;
                        if (level.items == null) continue;
                        for (Item it : level.items) {
                            if (it.code == null || it.name == null) continue;
                            // resolve parent by provided parent code if exists
                            Subdivision parent = null;
                            if (it.parent != null) {
                                parent = createdByCode.get(it.parent);
                                if (parent == null) {
                                    // try DB
                                    parent = subdivisionRepository.findByPays_IdAndCode(paysId, it.parent).orElse(null);
                                }
                            }
                            Subdivision s = subdivisionRepository.findByPays_IdAndCode(paysId, it.code).orElseGet(() -> Subdivision.builder().pays(paysRef).code(it.code).build());
                            s.setNom(it.name);
                            s.setNiveau(lvl);
                            s.setParent(parent);
                            s = subdivisionRepository.save(s);
                            createdByCode.put(it.code, s);
                            subdivUpserts++;
                        }
                    }
                }
            }
        }
        Map<String, Object> out = new HashMap<>();
        out.put("paysUpserts", paysUpserts);
        out.put("subdivUpserts", subdivUpserts);
        return out;
    }

    /**
     * Import all countries from RestCountries API (https://restcountries.com).
     * Only upserts Pays (code, nom). No subdivisions are imported.
     */
    @Transactional
    public Map<String, Object> importFromRestCountries() throws Exception {
        RestTemplate rt = new RestTemplate();
        ResponseEntity<String> resp = rt.getForEntity("https://restcountries.com/v3.1/all?fields=cca2,name", String.class);
        if (!resp.getStatusCode().is2xxSuccessful() || resp.getBody() == null) {
            throw new RuntimeException("RestCountries API error: " + resp.getStatusCode());
        }

        var root = objectMapper.readTree(resp.getBody());
        int paysUpserts = 0;
        if (root.isArray()) {
            for (var node : root) {
                var codeNode = node.get("cca2");
                var nameNode = node.path("name").get("common");
                if (codeNode == null || nameNode == null) continue;
                String code = codeNode.asText();
                String name = nameNode.asText();
                if (code == null || code.isBlank() || name == null || name.isBlank()) continue;
                // Upsert Pays by code
                Pays pays = paysRepository.findByCode(code).orElseGet(() -> Pays.builder().code(code).nom(name).build());
                pays.setNom(name);
                paysRepository.save(pays);
                paysUpserts++;
            }
        }
        Map<String, Object> out = new HashMap<>();
        out.put("paysUpserts", paysUpserts);
        out.put("subdivUpserts", 0);
        return out;
    }

    // ================= GeoNames Import (Admin1..Admin3) =================
    @Transactional
    public Map<String, Object> importGeoNamesSubdivisionsForIso2(String iso2) throws Exception {
        ensureGeoNamesConfigured();
        RestTemplate rt = new RestTemplate();
        // Find country by ISO2 in DB
        var paysOpt = paysRepository.findByCode(iso2);
        if (paysOpt.isEmpty()) throw new RuntimeException("Pays introuvable: " + iso2);
        Pays pays = paysOpt.get();
        // Resolve country geonameId
        String urlCountry = "http://api.geonames.org/countryInfoJSON?country=" + iso2 + "&username=" + geonamesUsername;
        var countryJson = objectMapper.readTree(rt.getForObject(urlCountry, String.class));
        var geonameIdNode = countryJson.path("geonames").isArray() && countryJson.path("geonames").size()>0 ? countryJson.path("geonames").get(0).get("geonameId") : null;
        if (geonameIdNode == null) throw new RuntimeException("GeoNames countryInfoJSON introuvable pour " + iso2);
        long countryGeonameId = geonameIdNode.asLong();

        int upserts = 0;
        // Level 1
        List<Subdivision> level1 = new ArrayList<>();
        for (var n1 : fetchChildren(rt, countryGeonameId)) {
            Subdivision s1 = upsertSubdivision(pays, String.valueOf(n1.path("geonameId").asLong()), n1.path("name").asText(), 1, null);
            upserts++;
            level1.add(s1);
        }
        // Level 2
        List<Subdivision> level2 = new ArrayList<>();
        for (int i=0;i<level1.size();i++) {
            Subdivision p1 = level1.get(i);
            for (var n2 : fetchChildren(rt, Long.parseLong(p1.getCode()))) {
                Subdivision s2 = upsertSubdivision(pays, String.valueOf(n2.path("geonameId").asLong()), n2.path("name").asText(), 2, p1);
                upserts++; level2.add(s2);
            }
        }
        // Level 3
        for (int i=0;i<level2.size();i++) {
            Subdivision p2 = level2.get(i);
            for (var n3 : fetchChildren(rt, Long.parseLong(p2.getCode()))) {
                upsertSubdivision(pays, String.valueOf(n3.path("geonameId").asLong()), n3.path("name").asText(), 3, p2);
                upserts++;
            }
        }
        Map<String, Object> out = new HashMap<>();
        out.put("pays", iso2);
        out.put("subdivUpserts", upserts);
        return out;
    }

    @Transactional
    public Map<String, Object> importGeoNamesSubdivisionsForIso2List(List<String> iso2List) throws Exception {
        int total = 0;
        for (String iso : iso2List) {
            var r = importGeoNamesSubdivisionsForIso2(iso);
            total += (int) r.getOrDefault("subdivUpserts", 0);
            // small delay to be nice with GeoNames
            try { Thread.sleep(300); } catch (InterruptedException ignored) {}
        }
        Map<String, Object> out = new HashMap<>();
        out.put("subdivUpserts", total);
        return out;
    }

    private Iterable<com.fasterxml.jackson.databind.JsonNode> fetchChildren(RestTemplate rt, long geonameId) throws Exception {
        String url = "http://api.geonames.org/childrenJSON?geonameId=" + geonameId + "&username=" + geonamesUsername + "&maxRows=1000";
        var json = objectMapper.readTree(rt.getForObject(url, String.class));
        var arr = json.path("geonames");
        if (arr == null || !arr.isArray()) return Collections.emptyList();
        List<com.fasterxml.jackson.databind.JsonNode> list = new ArrayList<>();
        arr.forEach(list::add);
        return list;
    }

    private Subdivision upsertSubdivision(Pays pays, String code, String name, int niveau, Subdivision parent) {
        if (code == null || name == null) return null;
        Subdivision s = subdivisionRepository.findByPays_IdAndCode(pays.getId(), code)
                .orElseGet(() -> Subdivision.builder().pays(pays).code(code).build());
        s.setNom(name);
        s.setNiveau(niveau);
        s.setParent(parent);
        return subdivisionRepository.save(s);
    }

    private void ensureGeoNamesConfigured() {
        if (geonamesUsername == null || geonamesUsername.isBlank()) {
            throw new IllegalStateException("Configurer geonames.username dans application.properties");
        }
    }
}
