package com.campost.dmp.facturation.controller;



import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.client.entity.Client;
import com.campost.dmp.client.repository.ClientRepository;
import com.campost.dmp.facturation.entity.Envoi;
import com.campost.dmp.facturation.entity.Facture;
import com.campost.dmp.facturation.repository.ColisRepository;
import com.campost.dmp.facturation.repository.EnvoiRepository;
import com.campost.dmp.facturation.repository.FactureRepository;
import com.campost.dmp.facturation.service.ParametreSystemeService;
import com.campost.dmp.facturation.service.PdfReceiptService;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

@RestController
@RequestMapping("/api/factures")
@RequiredArgsConstructor
public class FactureController {

    private final FactureRepository repo;
    private final EnvoiRepository envoiRepo;
    private final ColisRepository colisRepo;
    private final ParametreSystemeService paramService;
    private final AgenceRepository agenceRepo;
    private final ClientRepository clientRepo;

    /*public FactureController(FactureRepository repo, EnvoiRepository envoiRepo, ColisRepository colisRepo,
                             ParametreSystemeService paramService, AgenceRepository agenceRepo,
                             ClientRepository clientRepo) {
        this.repo = repo;
        this.envoiRepo = envoiRepo;
        this.colisRepo = colisRepo;
        this.paramService = paramService;
        this.agenceRepo = agenceRepo;
        this.clientRepo = clientRepo;
    }*/

    @GetMapping
    public List<Facture> list() { return repo.findAll(); }

    @GetMapping("/{id}")
    public ResponseEntity<Facture> get(@PathVariable Long id) { return repo.findById(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.status(404).build()); }

    @PostMapping
    public ResponseEntity<Facture> create(@Valid @RequestBody Facture payload) {
        if (payload.getId() != null) return ResponseEntity.badRequest().build();
        Facture saved = repo.save(payload);
        return ResponseEntity.created(URI.create("/api/factures/" + saved.getId())).body(saved);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Facture> update(@PathVariable Long id, @Valid @RequestBody Facture payload) {
        return repo.findById(id).map(existing -> {
            if (existing.getStatut() == Facture.StatutFacture.ARCHIVEE) {
                return ResponseEntity.status(409).body(existing);
            }
            existing.setNumero(payload.getNumero());
            existing.setClientId(payload.getClientId());
            existing.setAgenceId(payload.getAgenceId());
            existing.setTva(payload.getTva());
            existing.setTotalHt(payload.getTotalHt());
            existing.setTotalTtc(payload.getTotalTtc());
            existing.setStatut(payload.getStatut());
            existing.getLignes().clear();
            if (payload.getLignes() != null) {
                payload.getLignes().forEach(l -> { l.setFacture(existing); existing.getLignes().add(l); });
            }
            return ResponseEntity.ok(repo.save(existing));
        }).orElseGet(() -> ResponseEntity.status(404).build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        // Suppression de facture désactivée: aucune facture ne peut être supprimée.
        return ResponseEntity.status(405).build();
    }

    public static class FactureMoisRow {
        public Long id;
        public String numeroEnvoi;
        public java.time.Instant dateDepot;
        public String destination;
        public java.math.BigDecimal totalTtc;
        public String statut;
    }

    public static class FactureMoisPayload {
        public Long clientId;
        public String month; // YYYY-MM
    }

   /* @GetMapping(value = "/mois", params = {"clientId","month"})
    public ResponseEntity<?> factureMois(@RequestParam Long clientId, @RequestParam String month) {
        LocalDate first = LocalDate.parse(month + "-01");
        LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
        java.time.Instant df = first.atStartOfDay().toInstant(ZoneOffset.UTC);
        java.time.Instant dt = last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        var page = org.springframework.data.domain.PageRequest.of(0, 1000, org.springframework.data.domain.Sort.by("dateDepot").ascending());
        var res = envoiRepo.search(null, null, null, clientId, null, df, dt, null, null, page);
        List<FactureMoisRow> rows = new ArrayList<>();
        java.math.BigDecimal totalBrut = java.math.BigDecimal.ZERO;
        for (Envoi e : res.getContent()) {
            FactureMoisRow r = new FactureMoisRow();
            r.id = e.getId();
            r.numeroEnvoi = e.getNumeroEnvoi();
            r.dateDepot = e.getDateDepot();
            String ville = e.getDestVille();
            String pays = e.getDestPays();
            r.destination = (ville != null && !ville.isBlank() && pays != null && !pays.isBlank()) ? (ville + ", " + pays)
                    : (ville != null && !ville.isBlank()) ? ville
                    : (pays != null && !pays.isBlank()) ? pays : null;
            r.totalTtc = e.getTotalTtc();
            r.statut = e.getStatut();
            rows.add(r);
            if (e.getTotalTtc() != null) totalBrut = totalBrut.add(e.getTotalTtc());
        }

        // Vérifier s'il existe une facture mensuelle archivée pour ce client et ce mois
        java.math.BigDecimal totalFacture = totalBrut;
        java.math.BigDecimal remiseMontant = java.math.BigDecimal.ZERO;
        java.math.BigDecimal remisePct = java.math.BigDecimal.ZERO;
        for (Facture f : repo.findAll()) {
            if (!java.util.Objects.equals(f.getClientId(), clientId)) continue;
            LocalDate d = f.getDateEmission();
            if (d != null && d.getYear() == first.getYear() && d.getMonthValue() == first.getMonthValue()) {
                if (f.getTotalTtc() != null && f.getTotalTtc().compareTo(totalBrut) < 0 && totalBrut.compareTo(java.math.BigDecimal.ZERO) > 0) {
                    totalFacture = f.getTotalTtc();
                    remiseMontant = totalBrut.subtract(totalFacture).setScale(2, java.math.RoundingMode.HALF_UP);
                    remisePct = remiseMontant.multiply(new java.math.BigDecimal("100"))
                            .divide(totalBrut, 2, java.math.RoundingMode.HALF_UP);
                }
                break;
            }
        }

        return ResponseEntity.ok(java.util.Map.of(
                "rows", rows,
                "totalTtcBrut", totalBrut,
                "totalTtc", totalFacture,
                "remiseMontant", remiseMontant,
                "remisePct", remisePct
        ));
    }

    @GetMapping("/mois/pdf")
    public ResponseEntity<byte[]> factureMoisPdf(@RequestParam Long clientId, @RequestParam String month) {
        LocalDate first = LocalDate.parse(month + "-01");
        LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
        java.time.Instant df = first.atStartOfDay().toInstant(ZoneOffset.UTC);
        java.time.Instant dt = last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        var page = org.springframework.data.domain.PageRequest.of(0, 2000, org.springframework.data.domain.Sort.by("dateDepot").ascending());
        var res = envoiRepo.search(null, null, null, clientId, null, df, dt, null, null, page);

        // Récupérer infos client
        Client client = clientRepo.findById(clientId).orElse(null);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        var doc = new com.lowagie.text.Document(com.lowagie.text.PageSize.A4);
        try {
            com.lowagie.text.pdf.PdfWriter.getInstance(doc, baos);
            doc.open();
            // En-tête avec logos CAMPOST et EMS si disponibles
            String company = paramService.get("COMPANY_NAME", "EMS COURSE CAMEROUN");
            String companyAddr = paramService.get("COMPANY_ADDRESS", "Boulevard du 20 mai,B.P:14411 Yaoundé");
            String companyPhones = paramService.get("COMPANY_PHONES", "+237 222 232 722 , +237 222 50 72 32");
            String companySite = paramService.get("COMPANY_WEBSITE", "www.campost.cm");

            com.lowagie.text.pdf.PdfPTable headerLogos = new com.lowagie.text.pdf.PdfPTable(3);
            headerLogos.setWidthPercentage(100);
            headerLogos.setWidths(new float[]{20f, 60f, 20f});

            com.lowagie.text.pdf.PdfPCell leftLogoCell = cellNoBorder("");
            try {
                String campostLogoPath = paramService.get("CAMPOST_LOGO_PATH", null);
                if (campostLogoPath != null && !campostLogoPath.isBlank()) {
                    com.lowagie.text.Image logoCampost = com.lowagie.text.Image.getInstance(campostLogoPath);
                    logoCampost.scaleToFit(80, 40);
                    leftLogoCell = new com.lowagie.text.pdf.PdfPCell(logoCampost, false);
                    leftLogoCell.setBorder(com.lowagie.text.Rectangle.NO_BORDER);
                    leftLogoCell.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_LEFT);
                }
            } catch (Exception ignore) {}

            // Au centre: seulement les coordonnées (adresse, téléphones, site)
            com.lowagie.text.pdf.PdfPCell titleCell = cellNoBorder(companyAddr + "\n" + companyPhones + "\n" + companySite);
            titleCell.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_CENTER);

            // À droite: logo EMS + nom du service (EMS COURSE CAMEROUN)
            com.lowagie.text.pdf.PdfPCell rightLogoCell = cellNoBorder("");
            try {
                String emsLogoPath = paramService.get("EMS_LOGO_PATH", null);
                if (emsLogoPath != null && !emsLogoPath.isBlank()) {
                    com.lowagie.text.Image logoEms = com.lowagie.text.Image.getInstance(emsLogoPath);
                    logoEms.scaleToFit(80, 40);

                    com.lowagie.text.pdf.PdfPTable rightInner = new com.lowagie.text.pdf.PdfPTable(1);
                    rightInner.setWidthPercentage(100);

                    com.lowagie.text.pdf.PdfPCell logoCell = new com.lowagie.text.pdf.PdfPCell(logoEms, false);
                    logoCell.setBorder(com.lowagie.text.Rectangle.NO_BORDER);
                    logoCell.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_RIGHT);
                    rightInner.addCell(logoCell);

                    com.lowagie.text.Font emsFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 10, com.lowagie.text.Font.BOLD);
                    com.lowagie.text.pdf.PdfPCell textCell = new com.lowagie.text.pdf.PdfPCell(new com.lowagie.text.Phrase(company, emsFont));
                    textCell.setBorder(com.lowagie.text.Rectangle.NO_BORDER);
                    textCell.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_RIGHT);
                    rightInner.addCell(textCell);

                    rightLogoCell = new com.lowagie.text.pdf.PdfPCell(rightInner);
                    rightLogoCell.setBorder(com.lowagie.text.Rectangle.NO_BORDER);
                    rightLogoCell.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_RIGHT);
                }
            } catch (Exception ignore) {}

            headerLogos.addCell(leftLogoCell);
            headerLogos.addCell(titleCell);
            headerLogos.addCell(rightLogoCell);
            doc.add(headerLogos);

            // En-tête client + facture
            com.lowagie.text.pdf.PdfPTable head = new com.lowagie.text.pdf.PdfPTable(2);
            head.setWidthPercentage(100);
            head.setWidths(new float[]{60f, 40f});
            String clientBlock = (client != null ? (
                    (client.getRaisonSociale() != null ? client.getRaisonSociale() + "\n" : "") +
                    (client.getAdresse() != null ? client.getAdresse() + "\n" : "") +
                    (client.getVille() != null ? client.getVille() + (client.getPays() != null ? ", " + client.getPays() : "") + "\n" : "") +
                    (client.getTel() != null ? "TEL: " + client.getTel() + "\n" : "") +
                    (client.getNif() != null ? "NIU: " + client.getNif() + "\n" : "")
            ) : "");
            head.addCell(cellNoBorder(clientBlock));

            java.time.format.DateTimeFormatter dfmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").withZone(java.time.ZoneOffset.UTC);
            String today = dfmt.format(java.time.Instant.now());
            // Échéance : un mois à partir du jour de génération de la facture
            LocalDate echeanceDate = LocalDate.now().plusMonths(1);
            String echeance = dfmt.format(echeanceDate.atStartOfDay().toInstant(ZoneOffset.UTC));
            String rightBlock = "Facture N°: " + ("" + java.util.UUID.randomUUID()).substring(0, 8).toUpperCase() + "\n" +
                    "DATE: " + today + "\n" +
                    "PERIODE: " + month + "\n" +
                    "ECHEANCE: " + echeance + "\n";
            head.addCell(cellNoBorder(rightBlock));
            doc.add(head);

            doc.add(spacer());

            // Tableau détaillé
            com.lowagie.text.pdf.PdfPTable table = new com.lowagie.text.pdf.PdfPTable(6);
            table.setWidthPercentage(100);
            table.setWidths(new float[]{8f, 18f, 18f, 28f, 14f, 14f});
            addHeader(table, "CODE", "DATE D'ENVOI", "N° D'ENVOI", "DESTINATION", "POIDS(gs)", "MONTANT");

            java.math.BigDecimal totalHt = java.math.BigDecimal.ZERO;
            java.math.BigDecimal totalTva = java.math.BigDecimal.ZERO;
            java.math.BigDecimal totalTtc = java.math.BigDecimal.ZERO;

            int idx = 1;
            for (Envoi e : res.getContent()) {
                String date = e.getDateDepot() != null ? dfmt.format(e.getDateDepot()) : "";
                String ville = e.getDestVille();
                String pays = e.getDestPays();
                String dest = (ville != null && !ville.isBlank() && pays != null && !pays.isBlank()) ? (ville + ", " + pays)
                        : (ville != null && !ville.isBlank()) ? ville
                        : (pays != null && !pays.isBlank()) ? pays : "";
                // poids total en grammes: les Colis sont enregistrés en kg -> somme*1000
                java.math.BigDecimal poidsKg = colisRepo.sumPoidsByEnvoiIds(java.util.List.of(e.getId())).stream()
                        .filter(r -> ((Long) r[0]).equals(e.getId()))
                        .map(r -> (java.math.BigDecimal) r[1])
                        .findFirst().orElse(java.math.BigDecimal.ZERO);
                java.math.BigDecimal poidsG = poidsKg.multiply(new java.math.BigDecimal("1000")).setScale(0, java.math.RoundingMode.HALF_UP);

                addRow(table,
                        String.valueOf(idx++),
                        date,
                        e.getNumeroEnvoi(),
                        dest,
                        poidsG.toPlainString(),
                        fmt(e.getTotalTtc())
                );

                if (e.getTotalHt() != null) totalHt = totalHt.add(e.getTotalHt());
                if (e.getTotalTva() != null) totalTva = totalTva.add(e.getTotalTva());
                if (e.getTotalTtc() != null) totalTtc = totalTtc.add(e.getTotalTtc());
            }

            // Si une facture mensuelle archivée existe pour ce client et ce mois,
            // aligner les totaux sur cette facture et calculer une éventuelle remise.
            java.math.BigDecimal remiseMontant = java.math.BigDecimal.ZERO;
            java.math.BigDecimal remisePct = java.math.BigDecimal.ZERO;
            Facture archiveFacture = null;
            for (Facture f : repo.findAll()) {
                if (!java.util.Objects.equals(f.getClientId(), clientId)) continue;
                LocalDate d = f.getDateEmission();
                if (d != null && d.getYear() == first.getYear() && d.getMonthValue() == first.getMonthValue()) {
                    archiveFacture = f;
                    break;
                }
            }
            if (archiveFacture != null && archiveFacture.getTotalTtc() != null && totalTtc.compareTo(java.math.BigDecimal.ZERO) > 0) {
                java.math.BigDecimal factureTtc = archiveFacture.getTotalTtc();
                if (factureTtc.compareTo(totalTtc) < 0) {
                    remiseMontant = totalTtc.subtract(factureTtc).setScale(2, java.math.RoundingMode.HALF_UP);
                    remisePct = remiseMontant.multiply(new java.math.BigDecimal("100"))
                            .divide(totalTtc, 2, java.math.RoundingMode.HALF_UP);
                    totalTtc = factureTtc;
                    if (archiveFacture.getTotalHt() != null) totalHt = archiveFacture.getTotalHt();
                    if (archiveFacture.getTva() != null) totalTva = archiveFacture.getTva();
                }
            }

            // TOTAL
            com.lowagie.text.pdf.PdfPCell tCell = new com.lowagie.text.pdf.PdfPCell(new com.lowagie.text.Phrase("TOTAL"));
            tCell.setColspan(5);
            table.addCell(tCell);
            table.addCell(fmt(totalTtc));
            doc.add(table);

            doc.add(spacer());

            // Récap bas de page
            java.math.BigDecimal prelevPct = new java.math.BigDecimal(paramService.get("PRELEVEMENT_PCT", "0"));
            java.math.BigDecimal prelev = totalTtc.multiply(prelevPct).divide(new java.math.BigDecimal("100"), 2, java.math.RoundingMode.HALF_UP);
            java.math.BigDecimal acompte = java.math.BigDecimal.ZERO;
            java.math.BigDecimal net = totalTtc.subtract(prelev).subtract(acompte);

            com.lowagie.text.pdf.PdfPTable recap = new com.lowagie.text.pdf.PdfPTable(6);
            recap.setWidthPercentage(100);
            recap.setWidths(new float[]{16f, 16f, 20f, 16f, 16f, 16f});
            addFooterRow(recap, "TOTAL HT", fmt(totalHt), "TVA", fmt(totalTva), "PRELEVEMENT (" + prelevPct + "%)", fmt(prelev));
            if (remiseMontant.compareTo(java.math.BigDecimal.ZERO) > 0) {
                addFooterRow(recap, "REMISE (" + remisePct + "%)", fmt(remiseMontant), "", "", "", "");
            }
            addFooterRow(recap, "TOTAL TTC", fmt(totalTtc), "ACOMPTE", fmt(acompte), "NET A PAYER", fmt(net));
            doc.add(recap);

            doc.add(spacer());
            doc.add(new com.lowagie.text.Paragraph("Arrêté la présente facture à la somme de : " + fmt(totalTtc) + " Francs C.F.A TTC", new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 10)));
        } catch (Exception ex) {
            // ignore
        } finally {
            doc.close();
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"facture-" + month + ".pdf\"");
        return ResponseEntity.ok().headers(headers).body(baos.toByteArray());
    }

    @GetMapping("/mois/excel")
    public ResponseEntity<byte[]> factureMoisExcel(@RequestParam Long clientId, @RequestParam String month) {
        LocalDate first = LocalDate.parse(month + "-01");
        LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
        java.time.Instant df = first.atStartOfDay().toInstant(ZoneOffset.UTC);
        java.time.Instant dt = last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        var page = org.springframework.data.domain.PageRequest.of(0, 2000, org.springframework.data.domain.Sort.by("dateDepot").ascending());
        var res = envoiRepo.search(null, null, null, clientId, null, df, dt, null, null, page);
        StringBuilder sb = new StringBuilder();
        sb.append("Date;Numero;Destination;Statut;Total TTC\n");
        java.math.BigDecimal totalBrut = java.math.BigDecimal.ZERO;
        for (Envoi e : res.getContent()) {
            String date = e.getDateDepot() != null ? java.time.format.DateTimeFormatter.ISO_INSTANT.format(e.getDateDepot()) : "";
            String ville = e.getDestVille();
            String pays = e.getDestPays();
            String dest = (ville != null && !ville.isBlank() && pays != null && !pays.isBlank()) ? (ville + ", " + pays)
                    : (ville != null && !ville.isBlank()) ? ville
                    : (pays != null && !pays.isBlank()) ? pays : "";
            String ttc = e.getTotalTtc() == null ? "0.00" : e.getTotalTtc().setScale(2, java.math.RoundingMode.HALF_UP).toString();
            sb.append(String.join(";", List.of(date, e.getNumeroEnvoi(), dest, String.valueOf(e.getStatut()), ttc))).append("\n");
            if (e.getTotalTtc() != null) totalBrut = totalBrut.add(e.getTotalTtc());
        }

        // Si une facture archivée existe, aligner le total sur celle-ci et calculer la remise
        java.math.BigDecimal totalFacture = totalBrut;
        java.math.BigDecimal remiseMontant = java.math.BigDecimal.ZERO;
        for (Facture f : repo.findAll()) {
            if (!java.util.Objects.equals(f.getClientId(), clientId)) continue;
            LocalDate d = f.getDateEmission();
            if (d != null && d.getYear() == first.getYear() && d.getMonthValue() == first.getMonthValue()) {
                if (f.getTotalTtc() != null && f.getTotalTtc().compareTo(totalBrut) < 0 && totalBrut.compareTo(java.math.BigDecimal.ZERO) > 0) {
                    totalFacture = f.getTotalTtc();
                    remiseMontant = totalBrut.subtract(totalFacture).setScale(2, java.math.RoundingMode.HALF_UP);
                }
                break;
            }
        }

        sb.append(";;;;Total TTC brut;").append(totalBrut.setScale(2, java.math.RoundingMode.HALF_UP)).append("\n");
        if (remiseMontant.compareTo(java.math.BigDecimal.ZERO) > 0) {
            sb.append(";;;;Remise appliquée;").append(remiseMontant.setScale(2, java.math.RoundingMode.HALF_UP)).append("\n");
        }
        sb.append(";;;;TOTAL TTC FACTURE;").append(totalFacture.setScale(2, java.math.RoundingMode.HALF_UP));
        byte[] bytes = sb.toString().getBytes(StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"facture-" + month + ".csv\"");
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    // Archivage: génération d'une facture mensuelle persistée
    @PostMapping("/mois/generer")
    public ResponseEntity<?> genererFactureMois(@RequestParam Long clientId,
                                               @RequestParam String month,
                                               @RequestParam(name = "remisePct", required = false) java.math.BigDecimal remisePct) {
        LocalDate first = LocalDate.parse(month + "-01");
        LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
        java.time.Instant df = first.atStartOfDay().toInstant(ZoneOffset.UTC);
        java.time.Instant dt = last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        var page = org.springframework.data.domain.PageRequest.of(0, 5000, org.springframework.data.domain.Sort.by("dateDepot"));
        var envois = envoiRepo.search(null, null, null, clientId, null, df, dt, null, null, page).getContent();
        if (envois.isEmpty()) return ResponseEntity.badRequest().body(java.util.Map.of("error", "NO_DATA"));
        java.math.BigDecimal totalHt = java.math.BigDecimal.ZERO;
        java.math.BigDecimal totalTtc = java.math.BigDecimal.ZERO;
        java.math.BigDecimal tva = java.math.BigDecimal.ZERO;
        Long agenceId = null;
        for (Envoi e : envois) {
            if (e.getTotalHt() != null) totalHt = totalHt.add(e.getTotalHt());
            if (e.getTotalTva() != null) tva = tva.add(e.getTotalTva());
            if (e.getTotalTtc() != null) totalTtc = totalTtc.add(e.getTotalTtc());
            if (agenceId == null && e.getAgence().getId() != null) agenceId = e.getAgence().getId();
        }
        // Appliquer éventuellement une remise en pourcentage sur les montants
        java.math.BigDecimal remisePourcent = (remisePct == null) ? java.math.BigDecimal.ZERO : remisePct;
        if (remisePourcent.compareTo(java.math.BigDecimal.ZERO) < 0) remisePourcent = java.math.BigDecimal.ZERO;
        java.math.BigDecimal facteurRemise = java.math.BigDecimal.ONE;
        if (remisePourcent.compareTo(java.math.BigDecimal.ZERO) > 0) {
            facteurRemise = java.math.BigDecimal.ONE.subtract(
                    remisePourcent.divide(new java.math.BigDecimal("100"), 4, java.math.RoundingMode.HALF_UP)
            );
        }

        totalHt = totalHt.multiply(facteurRemise).setScale(2, java.math.RoundingMode.HALF_UP);
        tva = tva.multiply(facteurRemise).setScale(2, java.math.RoundingMode.HALF_UP);
        totalTtc = totalTtc.multiply(facteurRemise).setScale(2, java.math.RoundingMode.HALF_UP);

        String numero = generateNumero(first);
        Facture f = Facture.builder()
                .numero(numero)
                .dateEmission(first)
                .clientId(clientId)
                .agenceId(agenceId == null ? 0L : agenceId)
                .tva(tva)
                .totalHt(totalHt)
                .totalTtc(totalTtc)
                .statut(Facture.StatutFacture.EMISE)
                .build();
        var saved = repo.save(f);
        return ResponseEntity.ok(java.util.Map.of("id", saved.getId(), "numero", saved.getNumero(), "totalTtc", saved.getTotalTtc()));
    }

    @PostMapping("/{id}/archiver")
    public ResponseEntity<?> archiverFacture(@PathVariable Long id) {
        return repo.findById(id).map(f -> {
            if (f.getStatut() == Facture.StatutFacture.ARCHIVEE) {
                return ResponseEntity.ok(java.util.Map.of(
                        "id", f.getId(),
                        "numero", f.getNumero(),
                        "statut", f.getStatut().name()
                ));
            }
            f.setStatut(Facture.StatutFacture.ARCHIVEE);
            Facture saved = repo.save(f);
            return ResponseEntity.ok(java.util.Map.of(
                    "id", saved.getId(),
                    "numero", saved.getNumero(),
                    "statut", saved.getStatut().name()
            ));
        }).orElseGet(() -> ResponseEntity.status(404).body(java.util.Map.of("error", "FACTURE_NOT_FOUND")));
    }

        // Liste des factures archivées d'un client
        @GetMapping(value = "/mois", params = {"clientId"})
        public ResponseEntity<?> listFacturesArchivées(@RequestParam Long clientId) {
            var all = repo.findAll();
            java.util.List<java.util.Map<String, Object>> out = new java.util.ArrayList<>();
            for (var f : all) {
                if (!java.util.Objects.equals(f.getClientId(), clientId)) continue;
                out.add(java.util.Map.of(
                        "id", f.getId(),
                        "numero", f.getNumero(),
                        "dateEmission", f.getDateEmission().toString(),
                        "totalHt", f.getTotalHt(),
                        "tva", f.getTva(),
                        "totalTtc", f.getTotalTtc(),
                        "statut", f.getStatut().name()
                ));
            }
            out.sort(java.util.Comparator.comparing(m -> (String) m.get("dateEmission")));
            return ResponseEntity.ok(out);
        }

    // PDF/Excel par ID d'archive existante
    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> factureArchivePdf(@PathVariable Long id) {
        var opt = repo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        var f = opt.get();
        String month = String.format("%04d-%02d", f.getDateEmission().getYear(), f.getDateEmission().getMonthValue());
        return factureMoisPdf(f.getClientId(), month);
    }

    @GetMapping("/{id}/excel")
    public ResponseEntity<byte[]> factureArchiveExcel(@PathVariable Long id) {
        var opt = repo.findById(id);
        if (opt.isEmpty()) return ResponseEntity.notFound().build();
        var f = opt.get();
        String month = String.format("%04d-%02d", f.getDateEmission().getYear(), f.getDateEmission().getMonthValue());
        return factureMoisExcel(f.getClientId(), month);
    }

    // Helpers PDF
    private static com.lowagie.text.Paragraph spacer() {
        return new com.lowagie.text.Paragraph(" ");
    }
    private static com.lowagie.text.pdf.PdfPCell cellNoBorder(String text) {
        com.lowagie.text.pdf.PdfPCell c = new com.lowagie.text.pdf.PdfPCell(new com.lowagie.text.Phrase(text == null ? "" : text));
        c.setBorder(com.lowagie.text.Rectangle.NO_BORDER);
        return c;
    }
    private static void addHeader(com.lowagie.text.pdf.PdfPTable t, String... labels) {
        for (String s : labels) {
            com.lowagie.text.pdf.PdfPCell c = new com.lowagie.text.pdf.PdfPCell(new com.lowagie.text.Phrase(s, new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 9, com.lowagie.text.Font.BOLD)));
            c.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_CENTER);
            t.addCell(c);
        }
    }
    private static void addRow(com.lowagie.text.pdf.PdfPTable t, String... values) {
        for (String v : values) {
            com.lowagie.text.pdf.PdfPCell c = new com.lowagie.text.pdf.PdfPCell(new com.lowagie.text.Phrase(v == null ? "" : v, new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 9)));
            c.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_LEFT);
            t.addCell(c);
        }
    }
    private static void addFooterRow(com.lowagie.text.pdf.PdfPTable t, String l1, String v1, String l2, String v2, String l3, String v3) {
        addRow(t, l1, v1, l2, v2, l3, v3);
    }
    private static String fmt(java.math.BigDecimal v) {
        java.math.BigDecimal x = v == null ? java.math.BigDecimal.ZERO : v;
        return x.setScale(2, java.math.RoundingMode.HALF_UP).toString();
    }
    private static String generateNumero(LocalDate firstOfMonth) {
        return String.format("%02d%04d%s", firstOfMonth.getMonthValue(), firstOfMonth.getYear(), java.util.UUID.randomUUID().toString().substring(0,4).toUpperCase());
    }*/
}
