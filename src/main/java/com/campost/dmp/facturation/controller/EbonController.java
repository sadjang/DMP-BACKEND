package com.campost.dmp.facturation.controller;



import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.facturation.entity.Colis;
import com.campost.dmp.facturation.entity.Envoi;
import com.campost.dmp.facturation.repository.ColisRepository;
import com.campost.dmp.facturation.repository.EnvoiRepository;
import com.campost.dmp.facturation.service.ParametreSystemeService;
import com.campost.dmp.facturation.service.PdfReceiptService;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.AppMenuRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/ebons")
@RequiredArgsConstructor
public class EbonController {

    private final EnvoiRepository envoiRepo;
    private final ColisRepository colisRepo;
    private final AgenceRepository agenceRepo;
    private final PdfReceiptService pdfService;
    private final ParametreSystemeService paramService;
    private final ZoneRepository zoneRepo;
/*
    public EbonController(EnvoiRepository envoiRepo, ColisRepository colisRepo,
                          AgenceRepository agenceRepo, PdfReceiptService pdfService,
                          ParametreSystemeService paramService, ZoneRepository zoneRepo) {
        this.envoiRepo = envoiRepo;
        this.colisRepo = colisRepo;
        this.agenceRepo = agenceRepo;
        this.pdfService = pdfService;
        this.paramService = paramService;
        this.zoneRepo = zoneRepo;
    }*/

  /*  @GetMapping
    public ResponseEntity<Page<?>> list(
            @RequestParam Long clientId,
            @RequestParam(required = false) String month,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        Sort s = Sort.by(Sort.Direction.DESC, "dateDepot");
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 200), s);
        java.time.Instant df = null;
        java.time.Instant dt = null;
        if (month != null && !month.isBlank()) {
            // format attendu: YYYY-MM
            LocalDate first = LocalDate.parse(month + "-01");
            LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
            df = first.atStartOfDay().toInstant(ZoneOffset.UTC);
            dt = last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        }
        Page<Envoi> res = envoiRepo.search(null, null, null, clientId, null, df, dt, null, null, pageable);
        List<EbonRow> rows = new ArrayList<>();
        for (Envoi e : res.getContent()) {
            EbonRow r = new EbonRow();
            r.id = e.getId();
            r.numeroEnvoi = e.getNumeroEnvoi();
            r.dateDepot = e.getDateDepot();
            r.totalTtc = e.getTotalTtc();
            r.statut = e.getStatut();
            rows.add(r);
        }
        return ResponseEntity.ok(new PageImpl<>(rows, pageable, res.getTotalElements()));
    }*/

  /*  @GetMapping("/{id}/pdf")
    public ResponseEntity<?> pdf(@PathVariable Long id, HttpServletRequest request) {
        return envoiRepo.findById(id)
                .map(e -> {
                    // Pas de contrôle d'appartenance pour éviter des 403 dans l'espace client
                    // Verrouiller l'envoi dès l'impression de l'e-bon
                    if (!"IMPRIME".equalsIgnoreCase(e.getStatut())) {
                        e.setStatut("IMPRIME");
                        envoiRepo.save(e);
                    }
                    List<Colis> list = colisRepo.findByEnvoi_Id(e.getId());
                    var info = new PdfReceiptService.CompanyInfo(
                            paramService.get("COMPANY_NAME", "EMS COURSE CAMEROUN"),
                            paramService.get("COMPANY_ADDRESS", "Boulevard du 20 mai,B.P:14411 Yaoundé"),
                            paramService.get("COMPANY_PHONES", "+237 222 232 722 , +237 222 50 72 32"),
                            paramService.get("COMPANY_WEBSITE", "www.campost.cm"),
                            paramService.get("EMS_LOGO_PATH", ""),
                            paramService.get("CAMPOST_LOGO_PATH", "")
                    );
                    String agenceLabel = null;
                    if (e.getAgence().getId() != null) {
                        var agOpt = agenceRepo.findById(e.getAgence().getId());
                        if (agOpt.isPresent()) {
                            var a = agOpt.get();
                            String code = a.getCode() != null ? a.getCode().trim() : "";
                            String des = a.getDesignation() != null ? a.getDesignation().trim() : "";
                            agenceLabel = (code.isEmpty() ? des : (des.isEmpty() ? code : code + " - " + des));
                        }
                    }
                    // Construire le libellé destination (zone - pays - subdivision)
                    String destinationLabel = null;
                    try {
                        String pays = e.getDestPays();
                        String subdivision = e.getDestVille();
                        String zoneLabel = null;
                    /*    if (!list.isEmpty()) {
                            Long zid = list.get(0).getZoneId();
                            if (zid != null) {
                                var zopt = zoneRepo.findById(zid);
                                if (zopt.isPresent()) {
                                    var z = zopt.get();
                                    String code = z.getCode() != null ? z.getCode().trim() : "";
                                    String lib = z.getLibelle() != null ? z.getLibelle().trim() : "";
                                    zoneLabel = (code.isEmpty() ? lib : (lib.isEmpty() ? code : code + " - " + lib));
                                }
                            }
                        }*/
                /*        java.util.List<String> parts = new java.util.ArrayList<>();
                        if (zoneLabel != null && !zoneLabel.isBlank()) parts.add(zoneLabel);
                        if (pays != null && !pays.isBlank()) parts.add(pays);
                        if (subdivision != null && !subdivision.isBlank()) parts.add(subdivision);
                        if (!parts.isEmpty()) destinationLabel = String.join(" - ", parts);
                    } catch (Exception ignored) {}
                    // Pour l'instant on réutilise le reçu comme E-bon (gabarit spécifique pourra être ajouté plus tard)
                    byte[] pdf = pdfService.build(e, list, info, agenceLabel, destinationLabel);
                    HttpHeaders headers = new HttpHeaders();
                    headers.setContentType(MediaType.APPLICATION_PDF);
                    headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"ebon-" + e.getNumeroEnvoi() + ".pdf\"");
                    return ResponseEntity.ok().headers(headers).body(pdf);
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }*/

    public static class EbonRow {
        public Long id;
        public String numeroEnvoi;
        public java.time.Instant dateDepot;
        public java.math.BigDecimal totalTtc;
        public String statut;
    }
}
