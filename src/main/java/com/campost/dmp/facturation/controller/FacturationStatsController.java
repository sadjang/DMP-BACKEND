package com.campost.dmp.facturation.controller;


import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.campost.dmp.client.repository.ClientRepository;
import com.campost.dmp.facturation.repository.ColisRepository;
import com.campost.dmp.facturation.repository.EnvoiRepository;
import com.campost.dmp.facturation.service.ParametreSystemeService;
import com.campost.dmp.facturation.service.PdfReceiptService;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;

import lombok.RequiredArgsConstructor;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;

@RestController
@RequestMapping("/api/stats/facturation")
@RequiredArgsConstructor
public class FacturationStatsController {

    private final EnvoiRepository envoiRepo;
    private final AgenceRepository agenceRepo;
    private final ClientRepository clientRepo;

    /*public FacturationStatsController(EnvoiRepository envoiRepo,
                                      AgenceRepository agenceRepo,
                                      ClientRepository clientRepo) {
        this.envoiRepo = envoiRepo;
        this.agenceRepo = agenceRepo;
        this.clientRepo = clientRepo;
    }*/

    public static class LigneAgence {
        public String region;
        public String agenceCode;
        public String agenceNom;
        public String clientType; // CONTRAT ou OCCASIONNEL
        public String clientCode;
        public String clientNom;
        public String month;
        public long nbNational;
        public long nbInternational;
        public BigDecimal poidsTotal; // en kg
        public BigDecimal totalTtc;
    }

   /* @GetMapping("/agences")
    public ResponseEntity<?> statsFacturationAgences(@RequestParam String month,
                                                     @RequestParam(name = "typeClient", required = false) String typeClient) {
        LocalDate first = LocalDate.parse(month + "-01");
        LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
        java.sql.Timestamp df = java.sql.Timestamp.from(first.atStartOfDay().toInstant(ZoneOffset.UTC));
        java.sql.Timestamp dt = java.sql.Timestamp.from(last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));

      //  var rows = envoiRepo.findFacturationStatsAgence(df, dt, typeClient);
        Instant dateFromInstant = df.toInstant();
        Instant dateToInstant = dt.toInstant();

        var rows = envoiRepo.findFacturationStatsAgence(dateFromInstant, dateToInstant, typeClient);

        List<LigneAgence> out = new ArrayList<>();

        Map<String, BigDecimal> totalParAgence = new LinkedHashMap<>();
        Map<String, BigDecimal> totalParRegion = new LinkedHashMap<>();

        for (Object[] r : rows) {
            LigneAgence l = new LigneAgence();
            l.region = Objects.toString(r[0], "");
            l.agenceCode = Objects.toString(r[1], "");
            l.agenceNom = Objects.toString(r[2], "");
            l.clientType = Objects.toString(r[3], "");
            l.clientCode = Objects.toString(r[4], "");
            l.clientNom = Objects.toString(r[5], "");
            l.month = Objects.toString(r[6], "");
            l.nbNational = r[7] == null ? 0L : ((Number) r[7]).longValue();
            l.nbInternational = r[8] == null ? 0L : ((Number) r[8]).longValue();
            l.poidsTotal = r[9] == null ? BigDecimal.ZERO : new BigDecimal(((Number) r[9]).toString());
            l.totalTtc = r[10] == null ? BigDecimal.ZERO : (BigDecimal) r[10];
            out.add(l);

            String agenceKey = l.region + "|" + l.agenceCode;
            totalParAgence.merge(agenceKey, l.totalTtc, BigDecimal::add);
            totalParRegion.merge(l.region, l.totalTtc, BigDecimal::add);
        }

        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("rows", out);
        resp.put("totalParAgence", totalParAgence);
        resp.put("totalParRegion", totalParRegion);
        return ResponseEntity.ok(resp);
    }
*/
  /*  @GetMapping("/agences/excel")
    public ResponseEntity<byte[]> statsFacturationAgencesExcel(@RequestParam String month,
                                                               @RequestParam(name = "typeClient", required = false) String typeClient) {
        LocalDate first = LocalDate.parse(month + "-01");
        LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
        java.sql.Timestamp df = java.sql.Timestamp.from(first.atStartOfDay().toInstant(ZoneOffset.UTC));
        java.sql.Timestamp dt = java.sql.Timestamp.from(last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));

      //  var rows = envoiRepo.findFacturationStatsAgence(df, dt, typeClient);
        Instant dateFromInstant = df.toInstant();
        Instant dateToInstant = dt.toInstant();

        var rows = envoiRepo.findFacturationStatsAgence(dateFromInstant, dateToInstant, typeClient);

        StringBuilder sb = new StringBuilder();

        String currentRegion = null;
        long regNbNat = 0L;
        long regNbInt = 0L;
        BigDecimal regPoids = BigDecimal.ZERO;
        BigDecimal regTotalTtc = BigDecimal.ZERO;

        for (Object[] r : rows) {
            String region = Objects.toString(r[0], "");
            String agenceCode = Objects.toString(r[1], "");
            String agenceNom = Objects.toString(r[2], "");
            String clientTypeVal = Objects.toString(r[3], "");
            String clientCode = Objects.toString(r[4], "");
            String clientNom = Objects.toString(r[5], "");
            String m = Objects.toString(r[6], "");
            long nbNat = r[7] == null ? 0L : ((Number) r[7]).longValue();
            long nbInt = r[8] == null ? 0L : ((Number) r[8]).longValue();
            BigDecimal poids = r[9] == null ? BigDecimal.ZERO : new BigDecimal(((Number) r[9]).toString());
            BigDecimal totalTtc = r[10] == null ? BigDecimal.ZERO : (BigDecimal) r[10];

            // Changement de région -> écrire le total de la région précédente
            if (currentRegion == null || !Objects.equals(currentRegion, region)) {
                if (currentRegion != null) {
                    sb.append("TOTAL REGION ").append(currentRegion)
                            .append(";;;;;")
                            .append(regNbNat).append(";")
                            .append(regNbInt).append(";")
                            .append(regPoids.setScale(2, BigDecimal.ROUND_HALF_UP)).append(";")
                            .append(regTotalTtc.setScale(2, BigDecimal.ROUND_HALF_UP)).append("\n\n");
                }

                currentRegion = region;
                sb.append("Region: ").append(region).append("\n");
                sb.append("Agence;Client type;Client code;Client nom;Mois;Nb national;Nb international;Poids total (kg);Montant TTC\n");

                regNbNat = 0L;
                regNbInt = 0L;
                regPoids = BigDecimal.ZERO;
                regTotalTtc = BigDecimal.ZERO;
            }

            sb.append(String.join(";", List.of(
                    agenceCode + " - " + agenceNom,
                    clientTypeVal,
                    clientCode,
                    clientNom,
                    m,
                    String.valueOf(nbNat),
                    String.valueOf(nbInt),
                    poids.setScale(2, BigDecimal.ROUND_HALF_UP).toString(),
                    totalTtc.setScale(2, BigDecimal.ROUND_HALF_UP).toString()
            ))).append("\n");

            regNbNat += nbNat;
            regNbInt += nbInt;
            regPoids = regPoids.add(poids);
            regTotalTtc = regTotalTtc.add(totalTtc);
        }

        // Dernière région
        if (currentRegion != null) {
            sb.append("TOTAL REGION ").append(currentRegion)
                    .append(";;;;;")
                    .append(regNbNat).append(";")
                    .append(regNbInt).append(";")
                    .append(regPoids.setScale(2, BigDecimal.ROUND_HALF_UP)).append(";")
                    .append(regTotalTtc.setScale(2, BigDecimal.ROUND_HALF_UP)).append("\n");
        }

        byte[] bytes = sb.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("text/csv; charset=UTF-8"));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=stats-facturation-" + month + ".csv");
        return ResponseEntity.ok().headers(headers).body(bytes);
    }

    @GetMapping("/agences/pdf")
    public ResponseEntity<byte[]> statsFacturationAgencesPdf(@RequestParam String month,
                                                             @RequestParam(name = "typeClient", required = false) String typeClient) {
        LocalDate first = LocalDate.parse(month + "-01");
        LocalDate last = first.withDayOfMonth(first.lengthOfMonth());
        java.sql.Timestamp df = java.sql.Timestamp.from(first.atStartOfDay().toInstant(ZoneOffset.UTC));
        java.sql.Timestamp dt = java.sql.Timestamp.from(last.plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));

       // var rows = envoiRepo.findFacturationStatsAgence(df, dt, typeClient);
        
        Instant dateFromInstant = df.toInstant();
        Instant dateToInstant = dt.toInstant();

        var rows = envoiRepo.findFacturationStatsAgence(dateFromInstant, dateToInstant, typeClient);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        var doc = new com.lowagie.text.Document(com.lowagie.text.PageSize.A4.rotate());
        try {
            com.lowagie.text.pdf.PdfWriter.getInstance(doc, baos);
            doc.open();

            com.lowagie.text.Paragraph title = new com.lowagie.text.Paragraph("Etat statistique facturation par agence - " + month,
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 14, com.lowagie.text.Font.BOLD));
            doc.add(title);
            doc.add(new com.lowagie.text.Paragraph(" "));
            com.lowagie.text.Font headerFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 10, com.lowagie.text.Font.BOLD);
            com.lowagie.text.Font normalFont = new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 9);

            String currentRegion = null;
            com.lowagie.text.pdf.PdfPTable table = null;
            long regNbNat = 0L;
            long regNbInt = 0L;
            BigDecimal regPoids = BigDecimal.ZERO;
            BigDecimal regTotalTtc = BigDecimal.ZERO;

            for (Object[] r : rows) {
                String region = Objects.toString(r[0], "");
                String agenceCode = Objects.toString(r[1], "");
                String agenceNom = Objects.toString(r[2], "");
                String clientTypeVal = Objects.toString(r[3], "");
                String clientCode = Objects.toString(r[4], "");
                String clientNom = Objects.toString(r[5], "");
                String m = Objects.toString(r[6], "");
                long nbNat = r[7] == null ? 0L : ((Number) r[7]).longValue();
                long nbInt = r[8] == null ? 0L : ((Number) r[8]).longValue();
                BigDecimal poids = r[9] == null ? BigDecimal.ZERO : new BigDecimal(((Number) r[9]).toString());
                BigDecimal totalTtc = r[10] == null ? BigDecimal.ZERO : (BigDecimal) r[10];

                // Changement de région -> finaliser le tableau précédent
                if (currentRegion == null || !Objects.equals(currentRegion, region)) {
                    if (currentRegion != null && table != null) {
                        addRegionTotalRow(table, regNbNat, regNbInt, regPoids, regTotalTtc, headerFont, normalFont);
                        doc.add(table);
                        doc.add(new com.lowagie.text.Paragraph(" "));
                    }

                    currentRegion = region;
                    com.lowagie.text.Paragraph regTitle = new com.lowagie.text.Paragraph("Région : " + (region == null || region.isEmpty() ? "(Non renseignée)" : region), headerFont);
                    doc.add(regTitle);
                    doc.add(new com.lowagie.text.Paragraph(" "));

                    table = new com.lowagie.text.pdf.PdfPTable(9);
                    table.setWidthPercentage(100);
                    table.setWidths(new float[]{16f, 10f, 12f, 18f, 10f, 10f, 11f, 11f, 12f});
                    addHeader(table, "Agence", "Type client", "Code client", "Client", "Mois", "Nb nat.", "Nb int.", "Poids (kg)", "Montant TTC");

                    regNbNat = 0L;
                    regNbInt = 0L;
                    regPoids = BigDecimal.ZERO;
                    regTotalTtc = BigDecimal.ZERO;
                }

                addRow(table,
                        agenceCode + " - " + agenceNom,
                        clientTypeVal,
                        clientCode,
                        clientNom,
                        m,
                        String.valueOf(nbNat),
                        String.valueOf(nbInt),
                        poids.setScale(2, BigDecimal.ROUND_HALF_UP).toString(),
                        totalTtc.setScale(2, BigDecimal.ROUND_HALF_UP).toString()
                );

                regNbNat += nbNat;
                regNbInt += nbInt;
                regPoids = regPoids.add(poids);
                regTotalTtc = regTotalTtc.add(totalTtc);
            }

            // Dernière région
            if (currentRegion != null && table != null) {
                addRegionTotalRow(table, regNbNat, regNbInt, regPoids, regTotalTtc, headerFont, normalFont);
                doc.add(table);
            }
        } catch (Exception ex) {
            // ignore
        } finally {
            doc.close();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=stats-facturation-" + month + ".pdf");
        return ResponseEntity.ok().headers(headers).body(baos.toByteArray());
    }

    private static void addHeader(com.lowagie.text.pdf.PdfPTable t, String... labels) {
        for (String s : labels) {
            com.lowagie.text.pdf.PdfPCell c = new com.lowagie.text.pdf.PdfPCell(new com.lowagie.text.Phrase(s,
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 9, com.lowagie.text.Font.BOLD)));
            c.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_CENTER);
            t.addCell(c);
        }
    }

    private static void addRow(com.lowagie.text.pdf.PdfPTable t, String... values) {
        for (String v : values) {
            com.lowagie.text.pdf.PdfPCell c = new com.lowagie.text.pdf.PdfPCell(new com.lowagie.text.Phrase(v == null ? "" : v,
                    new com.lowagie.text.Font(com.lowagie.text.Font.HELVETICA, 9)));
            c.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_LEFT);
            t.addCell(c);
        }
    }

    private static void addRegionTotalRow(com.lowagie.text.pdf.PdfPTable t,
                                          long nbNat,
                                          long nbInt,
                                          BigDecimal poids,
                                          BigDecimal totalTtc,
                                          com.lowagie.text.Font headerFont,
                                          com.lowagie.text.Font normalFont) {
        com.lowagie.text.pdf.PdfPCell label = new com.lowagie.text.pdf.PdfPCell(
                new com.lowagie.text.Phrase("TOTAL REGION", headerFont));
        label.setColspan(5);
        label.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_RIGHT);
        t.addCell(label);

        com.lowagie.text.pdf.PdfPCell cNat = new com.lowagie.text.pdf.PdfPCell(
                new com.lowagie.text.Phrase(String.valueOf(nbNat), normalFont));
        cNat.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_RIGHT);
        t.addCell(cNat);

        com.lowagie.text.pdf.PdfPCell cInt = new com.lowagie.text.pdf.PdfPCell(
                new com.lowagie.text.Phrase(String.valueOf(nbInt), normalFont));
        cInt.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_RIGHT);
        t.addCell(cInt);

        com.lowagie.text.pdf.PdfPCell cPoids = new com.lowagie.text.pdf.PdfPCell(
                new com.lowagie.text.Phrase(poids.setScale(2, BigDecimal.ROUND_HALF_UP).toString(), normalFont));
        cPoids.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_RIGHT);
        t.addCell(cPoids);

        com.lowagie.text.pdf.PdfPCell cTtc = new com.lowagie.text.pdf.PdfPCell(
                new com.lowagie.text.Phrase(totalTtc.setScale(2, BigDecimal.ROUND_HALF_UP).toString(), normalFont));
        cTtc.setHorizontalAlignment(com.lowagie.text.Element.ALIGN_RIGHT);
        t.addCell(cTtc);
    }*/
}
