package com.campost.dmp.referentiel.controller;



import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.entity.Subdivision;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.SubdivisionRepository;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@RestController
@RequestMapping("/api/subdivisions/import")
public class SubdivisionImportController {
    private final PaysRepository paysRepo;
    private final SubdivisionRepository subdivRepo;

    public SubdivisionImportController(PaysRepository paysRepo, SubdivisionRepository subdivRepo) {
        this.paysRepo = paysRepo;
        this.subdivRepo = subdivRepo;
    }

    @PostMapping(path = "/cm-csv", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, Object>> importCameroonCsv(@RequestParam("file") MultipartFile file) throws Exception {
        if (file == null || file.isEmpty()) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", "EMPTY_FILE");
            return ResponseEntity.badRequest().body(err);
        }
        // Ensure country exists
        Pays pays = paysRepo.findByCode("CM").orElseGet(() -> paysRepo.save(Pays.builder().code("CM").nom("Cameroun").build()));

        int rows = 0, regionsUpserts = 0, depsUpserts = 0, arrsUpserts = 0;
        try (BufferedReader br = new BufferedReader(new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8))) {
            String header = br.readLine(); // skip header
            String line;
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) continue;
                rows++;
                String[] parts = line.split(",", -1);
                if (parts.length < 4) continue;
                String paysCode = parts[0].trim();
                String regionNom = parts[1].trim();
                String depNom = parts[2].trim();
                String arrNom = parts[3].trim();
                if (paysCode.isBlank() || !paysCode.equalsIgnoreCase("CM")) continue;
                if (regionNom.isBlank() || depNom.isBlank() || arrNom.isBlank()) continue;

                // Upsert Region (level 1)
                String regCode = safeCode64(regionNom);
                Subdivision reg = upsertSubdivision(pays, regCode, regionNom, 1, null);
                regionsUpserts++;

                // Upsert Departement (level 2)
                String depCode = safeCode64(depNom);
                Subdivision dep = upsertSubdivision(pays, depCode, depNom, 2, reg);
                depsUpserts++;

                // Upsert Arrondissement (level 3)
                String arrCode = makeArrCode(dep.getCode(), arrNom);
                upsertSubdivision(pays, arrCode, arrNom, 3, dep);
                arrsUpserts++;
            }
        }
        Map<String, Object> out = new HashMap<>();
        out.put("rows", rows);
        out.put("regionsUpserts", regionsUpserts);
        out.put("departementsUpserts", depsUpserts);
        out.put("arrondissementsUpserts", arrsUpserts);
        return ResponseEntity.ok(out);
    }

    @PostMapping(path = "/cm-annexe-text-raw", consumes = MediaType.TEXT_PLAIN_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> importCameroonFromAnnexeRaw(@RequestBody String text,
                                                                           @RequestParam(name = "dryRun", defaultValue = "true") boolean dry) throws Exception {
        TextImportRequest req = new TextImportRequest();
        req.text = text; req.dryRun = dry;
        return importCameroonFromAnnexe(req);
    }

    public static class TextImportRequest { public String text; public Boolean dryRun; }

    @PostMapping(path = "/cm-annexe-text", consumes = MediaType.APPLICATION_JSON_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, Object>> importCameroonFromAnnexe(@RequestBody TextImportRequest body) throws Exception {
        if (body == null || body.text == null || body.text.isBlank()) {
            Map<String, Object> err = new HashMap<>(); err.put("error", "EMPTY_TEXT"); return ResponseEntity.badRequest().body(err);
        }
        boolean dry = body.dryRun != null && body.dryRun;
        Pays pays = paysRepo.findByCode("CM").orElseGet(() -> paysRepo.save(Pays.builder().code("CM").nom("Cameroun").build()));

        Pattern pRegion = Pattern.compile("^\\s*REGION\\s+(?:DU|DE LA|DE L['’]|DE)\\s+(.+)$", Pattern.CASE_INSENSITIVE);
        Pattern pDept = Pattern.compile("^\\s*DEPARTEMENT\\s+(DU|DE LA|DE L['’]|DE)\\s+(.+)$", Pattern.CASE_INSENSITIVE);
        Pattern pDeptPrefix = Pattern.compile("^\\s*DEPAR.*$", Pattern.CASE_INSENSITIVE);
        Pattern pDeptCont = Pattern.compile("^\\s*(1ENT|MENT)?\\s*(DU|DE LA|DE L['’]|DE)\\s+(.+)$", Pattern.CASE_INSENSITIVE);
        Pattern pCommune = Pattern.compile("^\\s*(COMMUNE|COMMUNAUTE\\s+URBAINE|COMMUNAUTE\\s+D['’]ARRONDISSEMENT)\\s+(?:D['’]?(?:E)?\\s+)?(.+)$", Pattern.CASE_INSENSITIVE);
        Pattern pNumber = Pattern.compile("^\\s*\\d+\\)\\s*$");

        String[] lines = body.text.split("\r?\n");
        String currentRegion = null; String currentDept = null; boolean carryDept = false;
        int regionsUpserts = 0, depsUpserts = 0, arrsUpserts = 0, rows = 0;
        List<Map<String, String>> sample = new ArrayList<>();

        // cache to avoid repeated lookups
        Map<String, Subdivision> regionCache = new HashMap<>();
        Map<String, Subdivision> deptCache = new HashMap<>();

        try {
            for (String rawLine : lines) {
                if (rawLine == null) continue;
                String line = rawLine.trim();
                if (line.isBlank()) continue;
                if (pNumber.matcher(line).matches()) continue;
                line = quickOcrFix(line);
                line = line.replace('\u2019', '\'');
                Matcher mR = pRegion.matcher(line);
                Matcher mD = pDept.matcher(line);
                Matcher mC = pCommune.matcher(line);
                if (carryDept) {
                    Matcher mc = pDeptCont.matcher(line);
                    if (mc.find()) {
                        currentDept = normalizeDisplay(mc.group(3));
                        if (!dry && currentRegion != null) {
                            String regCode = normalizeCode(currentRegion);
                            Subdivision reg = regionCache.get(regCode);
                            if (reg == null) {
                                reg = upsertSubdivision(pays, regCode, currentRegion, 1, null);
                                regionCache.put(regCode, reg);
                                regionsUpserts++;
                            }
                            String depCode = normalizeCode(currentDept);
                            Subdivision dep = upsertSubdivision(pays, depCode, currentDept, 2, reg);
                            deptCache.put(depCode, dep);
                            depsUpserts++;
                        }
                        carryDept = false;
                        continue;
                    }
                }
                if (mR.find()) {
                    currentRegion = normalizeDisplay(mR.group(1));
                    currentDept = null;
                    if (!dry) {
                        String regCode = safeCode64(currentRegion);
                        Subdivision reg = upsertSubdivision(pays, regCode, currentRegion, 1, null);
                        regionCache.put(regCode, reg);
                        regionsUpserts++;
                    }
                    continue;
                }
                if (mD.find()) {
                    // if no region yet, wait for a region before processing departments
                    if (currentRegion == null) { carryDept = true; continue; }
                    currentDept = normalizeDisplay(mD.group(2));
                    if (!dry) {
                        String regCode = safeCode64(currentRegion);
                        Subdivision reg = regionCache.get(regCode);
                        if (reg == null) {
                            reg = upsertSubdivision(pays, regCode, currentRegion, 1, null);
                            regionCache.put(regCode, reg);
                        }
                        String depCode = safeCode64(currentDept);
                        Subdivision dep = upsertSubdivision(pays, depCode, currentDept, 2, reg);
                        deptCache.put(depCode, dep);
                        depsUpserts++;
                    }
                    continue;
                }
                if (pDeptPrefix.matcher(line).find()) { carryDept = true; continue; }
                if (mC.find()) {
                    String name = normalizeDisplay(mC.group(2));
                    if (currentRegion == null || currentDept == null) continue; // skip until headers found
                    if (dry) {
                        Map<String, String> row = new HashMap<>();
                        row.put("region", currentRegion);
                        row.put("departement", currentDept);
                        row.put("commune", name);
                        if (sample.size() < 30) sample.add(row);
                        rows++;
                    } else {
                        String depCode = safeCode64(currentDept);
                        Subdivision dep = deptCache.get(depCode);
                        if (dep == null) {
                            String regCode = safeCode64(currentRegion);
                            Subdivision reg = regionCache.get(regCode);
                            if (reg == null) {
                                reg = upsertSubdivision(pays, regCode, currentRegion, 1, null);
                                regionCache.put(regCode, reg);
                            }
                            dep = upsertSubdivision(pays, depCode, currentDept, 2, reg);
                            deptCache.put(depCode, dep);
                            depsUpserts++;
                        }
                        String arrCode = makeArrCode(dep.getCode(), name);
                        upsertSubdivision(pays, arrCode, name, 3, dep);
                        arrsUpserts++; rows++;
                    }
                    continue;
                }
                // ignore other lines
            }
        } catch (Exception ex) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", ex.getClass().getSimpleName());
            err.put("message", ex.getMessage());
            err.put("region", currentRegion);
            err.put("departement", currentDept);
            return ResponseEntity.status(500).body(err);
        }

        Map<String, Object> out = new HashMap<>();
        out.put("rows", rows);
        out.put("regionsUpserts", regionsUpserts);
        out.put("departementsUpserts", depsUpserts);
        out.put("communesUpserts", arrsUpserts);
        if (dry) out.put("sample", sample);
        return ResponseEntity.ok(out);
    }

    private String quickOcrFix(String s) {
        // Fix common OCR issues seen in provided text
        String r = s;
        r = r.replaceAll("T1GNERE", "TIGNERE");
        r = r.replaceAll("1ER", "1ER"); // keep case
        r = r.replaceAll("I{2}", "II"); // ensure II
        r = r.replaceAll("\\b1\\b", "I");
        r = r.replaceAll("D1ANG", "DIANG");
        r = r.replaceAll("MBANJOCK", "MBANDJOCK"); // if appears
        r = r.replaceAll("B1PIND1", "BIPINDI");
        r = r.replaceAll("KR1B1", "KRIBI");
        r = r.replaceAll("PE1TE", "PETTE");
        r = r.replaceAll("MERl", "MERI");
        r = r.replaceAll("D1BOMBAR1", "DIBOMBARI");
        r = r.replaceAll("1LE-ALIFA", "ILE-ALIFA");
        r = r.replaceAll("D1BAMBA", "DIBAMBA");
        r = r.replaceAll("D1BOMBAR", "DIBOMBARI");
        r = r.replaceAll("Y0KODDEE", "YOKODOUE");
        return r;
    }

    private String normalizeDisplay(String input) {
        String s = input;
        s = s.replaceAll("\u00A0", " "); // nbsp
        s = s.replaceAll("\u2019", "'"); // curly apostrophe
        s = s.replaceAll("\s+", " ").trim();
        return s;
    }

    private Subdivision upsertSubdivision(Pays pays, String code, String nom, int niveau, Subdivision parent) {
        Subdivision s = subdivRepo.findByPays_IdAndCode(pays.getId(), code)
                .orElseGet(() -> Subdivision.builder().pays(pays).code(code).build());
        s.setNom(nom);
        s.setNiveau(niveau);
        s.setParent(parent);
        return subdivRepo.save(s);
    }

    private String normalizeCode(String input) {
        if (input == null) return null;
        String s = Normalizer.normalize(input, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "");
        s = s.replace('\u2019', '\'');
        s = s.toUpperCase(Locale.ROOT);
        // Replace roman numerals before non-alphanum cleanup to keep tokens
        s = replaceRomanNumerals(s);
        s = s.replaceAll("[^A-Z0-9]+", "_");
        s = s.replaceAll("_+", "_");
        s = s.replaceAll("^_", "").replaceAll("_$", "");
        return s;
    }

    private String replaceRomanNumerals(String s) {
        // Handle common roman numerals used in arrondissement names (I..X)
        s = s.replaceAll("\\bVIII\\b", "8");
        s = s.replaceAll("\\bVII\\b", "7");
        s = s.replaceAll("\\bVI\\b", "6");
        s = s.replaceAll("\\bV\\b", "5");
        s = s.replaceAll("\\bIV\\b", "4");
        s = s.replaceAll("\\bIII\\b", "3");
        s = s.replaceAll("\\bII\\b", "2");
        s = s.replaceAll("\\bI\\b", "1");
        s = s.replaceAll("\\bX\\b", "10");
        return s;
    }

    private String safeCode64(String input) {
        String base = normalizeCode(input);
        if (base == null) return null;
        if (base.length() <= 64) return base;
        String h = shortHash(base, 10);
        int maxPrefix = Math.max(1, 64 - 1 - h.length());
        String prefix = base.substring(0, Math.min(base.length(), maxPrefix));
        String out = prefix + "_" + h;
        return out.length() > 64 ? out.substring(0, 64) : out;
    }

    private String makeArrCode(String parentCode, String arrName) {
        String arr = normalizeCode(arrName);
        String combined = (parentCode == null || parentCode.isBlank() ? "" : parentCode) + "_" + arr;
        if (combined.length() <= 64) return combined;
        String h = shortHash(parentCode + ":" + arr, 12);
        int maxPrefix = Math.max(1, 64 - 1 - h.length());
        String prefix = (parentCode == null ? "" : parentCode);
        if (prefix.length() > maxPrefix) prefix = prefix.substring(0, maxPrefix);
        String out = prefix + "_" + h;
        return out.length() > 64 ? out.substring(0, 64) : out;
    }

    private String shortHash(String s, int len) {
        String h = Integer.toHexString(Objects.hashCode(s));
        if (h.length() > len) return h.substring(0, len);
        if (h.length() < len) return (h + "0000000000000000").substring(0, len);
        return h;
    }
}
