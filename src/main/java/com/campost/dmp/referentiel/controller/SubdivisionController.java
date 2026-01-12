package com.campost.dmp.referentiel.controller;



import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.referentiel.entity.Subdivision;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.SubdivisionRepository;

import java.util.List;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.text.Normalizer;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/subdivisions")
public class SubdivisionController {
    private final SubdivisionRepository repo;
    private final PaysRepository paysRepo;

    public SubdivisionController(SubdivisionRepository repo, PaysRepository paysRepo) { this.repo = repo; this.paysRepo = paysRepo; }

    static class SubdivisionView { public Long id; public Long paysId; public String code; public String nom; public Integer niveau; public Long parentId; }
    private SubdivisionView toView(Subdivision s) {
        SubdivisionView v = new SubdivisionView();
        v.id = s.getId(); v.paysId = s.getPays() != null ? s.getPays().getId() : null; v.code = s.getCode(); v.nom = s.getNom(); v.niveau = s.getNiveau(); v.parentId = s.getParent() != null ? s.getParent().getId() : null; return v;
    }

    @GetMapping
    public List<SubdivisionView> list(@RequestParam(name = "paysId", required = false) Long paysId,
                                      @RequestParam(name = "niveau", required = false) Integer niveau,
                                      @RequestParam(name = "parentId", required = false) Long parentId,
                                      @RequestParam(name = "q", required = false) String q) {
        List<Subdivision> list;
        if (parentId != null) list = repo.findByParent_Id(parentId);
        else if (paysId != null && niveau != null && q != null && !q.isBlank()) list = repo.findByPays_IdAndNiveauAndNomContainingIgnoreCase(paysId, niveau, q);
        else if (paysId != null && niveau != null) list = repo.findByPays_IdAndNiveau(paysId, niveau);
        else if (paysId != null) list = repo.findByPays_Id(paysId);
        else list = repo.findAll();
        return list.stream().map(this::toView).collect(Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<SubdivisionView> get(@PathVariable Long id) {
        return repo.findById(id).map(s -> ResponseEntity.ok(toView(s))).orElseGet(() -> ResponseEntity.status(404).build());
    }

    static class ArrondissementRow { public Long id; public String region; public String departement; public String arrondissement; }

    @GetMapping("/arrondissements")
    public ResponseEntity<List<ArrondissementRow>> listArrondissements(@RequestParam(name = "paysCode") String paysCode) {
        var p = paysRepo.findByCode(paysCode);
        if (p.isEmpty()) return ResponseEntity.status(404).build();
        List<Subdivision> arrs = repo.findByPays_IdAndNiveau(p.get().getId(), 3);
        List<ArrondissementRow> out = arrs.stream().map(a -> {
            ArrondissementRow r = new ArrondissementRow();
            r.id = a.getId(); r.arrondissement = a.getNom();
            Subdivision d = a.getParent();
            if (d != null) {
                r.departement = d.getNom();
                Subdivision rg = d.getParent();
                if (rg != null) r.region = rg.getNom();
            }
            return r;
        }).sorted(Comparator
                .comparing((ArrondissementRow x) -> x.region == null ? "" : x.region)
                .thenComparing(x -> x.departement == null ? "" : x.departement)
                .thenComparing(x -> x.arrondissement == null ? "" : x.arrondissement)
        ).collect(Collectors.toList());
        return ResponseEntity.ok(out);
    }

    @GetMapping("/count")
    public ResponseEntity<java.util.Map<String, Long>> count(@RequestParam(name = "paysCode") String paysCode,
                                                             @RequestParam(name = "niveau") Integer niveau) {
        var p = paysRepo.findByCode(paysCode);
        if (p.isEmpty()) return ResponseEntity.status(404).build();
        long c = 0;
        if (niveau != null) c = repo.findByPays_IdAndNiveau(p.get().getId(), niveau).size();
        else c = repo.findByPays_Id(p.get().getId()).size();
        java.util.Map<String, Long> out = new java.util.HashMap<>();
        out.put("count", c);
        return ResponseEntity.ok(out);
    }

    @GetMapping("/arrondissements/unique")
    public ResponseEntity<List<ArrondissementRow>> listArrondissementsUnique(@RequestParam(name = "paysCode") String paysCode) {
        var p = paysRepo.findByCode(paysCode);
        if (p.isEmpty()) return ResponseEntity.status(404).build();
        List<Subdivision> arrs = repo.findByPays_IdAndNiveau(p.get().getId(), 3);
        LinkedHashMap<String, ArrondissementRow> uniq = new LinkedHashMap<>();
        for (Subdivision a : arrs) {
            Subdivision d = a.getParent();
            Subdivision rg = d != null ? d.getParent() : null;
            String region = rg != null ? rg.getNom() : null;
            String depart = d != null ? d.getNom() : null;
            String arr = a.getNom();
            String key = (region != null ? normalizeKey(region) : "") + "|" + (depart != null ? normalizeKey(depart) : "") + "|" + normalizeKey(arr);
            if (!uniq.containsKey(key)) {
                ArrondissementRow r = new ArrondissementRow();
                r.id = a.getId(); r.region = region; r.departement = depart; r.arrondissement = arr;
                uniq.put(key, r);
            }
        }
        List<ArrondissementRow> out = uniq.values().stream()
                .sorted(Comparator
                        .comparing((ArrondissementRow x) -> x.region == null ? "" : x.region)
                        .thenComparing(x -> x.departement == null ? "" : x.departement)
                        .thenComparing(x -> x.arrondissement == null ? "" : x.arrondissement))
                .collect(Collectors.toList());
        return ResponseEntity.ok(out);
    }

    private String normalizeKey(String input) {
        if (input == null) return "";
        String s = Normalizer.normalize(input, Normalizer.Form.NFD).replaceAll("\\p{M}+", "");
        s = s.replace('\u2019', '\'');
        s = s.toUpperCase(Locale.ROOT);
        s = replaceRomanNumerals(s);
        s = s.replaceAll("[^A-Z0-9]+", "_");
        s = s.replaceAll("_+", "_");
        s = s.replaceAll("^_", "").replaceAll("_$", "");
        return s;
    }

    private String replaceRomanNumerals(String s) {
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
}
