package com.campost.dmp.facturation.service;



import com.campost.dmp.client.entity.Client;
import com.campost.dmp.client.repository.ClientRepository;
import com.campost.dmp.facturation.entity.Colis;
import com.campost.dmp.facturation.entity.Envoi;
import com.campost.dmp.facturation.repository.BonPriseEnChargeRepository;
import com.campost.dmp.facturation.repository.FactureRepository;
import com.campost.dmp.referentiel.repository.TarifContratRepository;
import com.campost.dmp.referentiel.repository.TauxRepository;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import lombok.RequiredArgsConstructor;

import com.lowagie.text.pdf.Barcode128;
import org.springframework.stereotype.Service;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PdfReceiptService {

    private static final Font TITLE = new Font(Font.HELVETICA, 12, Font.BOLD);
    private static final Font NORMAL = new Font(Font.HELVETICA, 10, Font.NORMAL);
    private static final Font BOLD = new Font(Font.HELVETICA, 10, Font.BOLD);
    private static final Logger log = LoggerFactory.getLogger(PdfReceiptService.class);
    private final ClientRepository clientRepo;

   /* public PdfReceiptService(ClientRepository clientRepo) {
        this.clientRepo = clientRepo;
    }*/

  /*  public byte[] build(Envoi e, List<Colis> colis, CompanyInfo info, String agenceLabel, String destinationLabel) {
        try {
            if (log.isInfoEnabled()) {
                log.info("PDF ENVOI numero={}, agenceLabel={}, destLabel={}", e.getNumeroEnvoi(), agenceLabel, destinationLabel);
                log.info("EXP: nom={}, adr={}, ville={}, pays={}, tel={}, email={}, deposantNom={}, deposantCni={}",
                        e.getExpedNom(), e.getExpedAdresse(), e.getExpedVille(), e.getExpedPays(), e.getExpedTel(), e.getExpedEmail(), e.getDeposantNom(), e.getDeposantCni());
                log.info("DEST: nom={}, adr={}, ville(subdiv)={}, pays={}, tel={}",
                        e.getDestNom(), e.getDestAdresse(), e.getDestVille(), e.getDestPays(), e.getDestTel());
            }
            // Fallback sender details from client if missing
            Client client = null;
            if ((isBlank(e.getExpedNom()) && isBlank(e.getExpedAdresse()) && isBlank(e.getExpedVille())
                    && isBlank(e.getExpedPays()) && isBlank(e.getExpedTel()) && isBlank(e.getExpedEmail()))
                    /*&& e.getClientId() != null) {
                try { client = clientRepo.findById(e.getClientId()).orElse(null); } catch (Exception ignore) {}*/
      /*      		  && e.getClient().getId() != null) {
                try { client = clientRepo.findById(e.getClient().getId()).orElse(null); } catch (Exception ignore) {}
           }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            Document doc = new Document(PageSize.A5);
            PdfWriter writer = PdfWriter.getInstance(doc, baos);
            doc.open();

            // Header with logos if available
            PdfPTable headerTable = new PdfPTable(3);
            headerTable.setWidthPercentage(100);
            headerTable.setWidths(new float[]{25f, 50f, 25f});
            PdfPCell leftLogo = new PdfPCell();
            leftLogo.setBorder(Rectangle.NO_BORDER);
            Image campost = loadImage(info.camPostLogoPath());
            if (campost != null) {
                campost.scaleToFit(80, 40);
                campost.setAlignment(Image.ALIGN_LEFT);
                leftLogo.addElement(capost(campost));
            }
            headerTable.addCell(leftLogo);

            PdfPCell center = new PdfPCell();
            center.setBorder(Rectangle.NO_BORDER);
            center.addElement(new Paragraph(info.name(), TITLE));
            String headerLine = nz(info.address())
                    + ",  Tel: " + nz(info.phones())
                    + ",  Site: " + nz(info.website());
            center.addElement(new Paragraph(headerLine, NORMAL));
            center.setHorizontalAlignment(Element.ALIGN_CENTER);
            headerTable.addCell(center);

            PdfPCell rightLogo = new PdfPCell();
            rightLogo.setBorder(Rectangle.NO_BORDER);
            Image ems = loadImage(info.emsLogoPath());
            if (ems != null) {
                ems.scaleToFit(80, 40);
                ems.setAlignment(Image.ALIGN_RIGHT);
                rightLogo.addElement(capost(ems));
            }
            headerTable.addCell(rightLogo);
            doc.add(headerTable);
            doc.add(Chunk.NEWLINE);

            // N° d'envoi + code-barres juste après le header
            PdfPTable numTable = new PdfPTable(1);
            numTable.setWidthPercentage(100);
            numTable.addCell(cell("N° de l'envoi", true));
            numTable.addCell(cell(e.getNumeroEnvoi(), false));
            doc.add(numTable);

            try {
                if (e.getNumeroEnvoi() != null && !e.getNumeroEnvoi().isBlank()) {
                    Barcode128 barcode = new Barcode128();
                    barcode.setCode(e.getNumeroEnvoi());
                    barcode.setCodeType(Barcode128.CODE128);
                    Image barcodeImage = barcode.createImageWithBarcode(writer.getDirectContent(), null, null);
                    barcodeImage.scalePercent(130f);
                    barcodeImage.setAlignment(Image.ALIGN_CENTER);
                    doc.add(barcodeImage);
                }
            } catch (Exception ignore) {
                // en cas d'échec de génération du code-barres, continuer sans bloquer le reçu
            }

            doc.add(Chunk.NEWLINE);

            // Meta table (agence, date, destination)
            PdfPTable meta = new PdfPTable(2);
            meta.setWidthPercentage(100);
            meta.addCell(cell("Agence", true));
            //String ag = (agenceLabel != null && !agenceLabel.isBlank()) ? agenceLabel : String.valueOf(e.getAgenceId());
            String ag = (agenceLabel != null && !agenceLabel.isBlank()) ? agenceLabel : String.valueOf(e.getAgence().getId());
            
            meta.addCell(cell(ag, false));
            meta.addCell(cell("Date de dépôt", true));
            String date = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
                    .withZone(ZoneId.systemDefault())
                    .format(e.getDateDepot());
            meta.addCell(cell(date, false));
            // Destination label (zone-pays-subdivision)
            if (destinationLabel != null && !destinationLabel.isBlank()) {
                meta.addCell(cell("Destination", true));
                meta.addCell(cell(destinationLabel, false));
            }
            doc.add(meta);
            doc.add(Chunk.NEWLINE);

            // Expéditeur / Destinataire
            PdfPTable parties = new PdfPTable(2);
            parties.setWidthPercentage(100);
            PdfPCell exp = new PdfPCell();
            exp.addElement(new Paragraph("EXPÉDITEUR", BOLD));
            String sNom = firstNonBlank(e.getExpedNom(), client == null ? null : firstNonBlank(client.getRaisonSociale(), client.getCode()));
            String sAdr = firstNonBlank(e.getExpedAdresse(), client == null ? null : client.getAdresse());
    //////        String sVille = firstNonBlank(e.getExpedVille(), client == null ? null : client.getVille());
    ///////////////        String sPays = firstNonBlank(e.getExpedPays(), client == null ? null : client.getPays());
            String sTel = firstNonBlank(e.getExpedTel(), client == null ? null : client.getTel());
            String sEmail = firstNonBlank(e.getExpedEmail(), client == null ? null : client.getEmail());

            exp.addElement(new Paragraph("Nom: " + nz(sNom), NORMAL));
            if (!isBlank(sAdr)) exp.addElement(new Paragraph("Adresse: " + nz(sAdr), NORMAL));
          /////  if (!isBlank(sVille)) exp.addElement(new Paragraph("Ville: " + nz(sVille), NORMAL));
         ////   if (!isBlank(sPays)) exp.addElement(new Paragraph("Pays: " + nz(sPays), NORMAL));
            exp.addElement(new Paragraph("Tel: " + nz(sTel), NORMAL));
            if (!isBlank(sEmail)) {
                exp.addElement(new Paragraph("Email: " + nz(sEmail), NORMAL));
            }
            if ((e.getDeposantNom() != null && !e.getDeposantNom().isBlank()) || (e.getDeposantCni() != null && !e.getDeposantCni().isBlank())) {
                exp.addElement(new Paragraph("Déposant: " + nz(e.getDeposantNom()), NORMAL));
                exp.addElement(new Paragraph("CNI: " + nz(e.getDeposantCni()), NORMAL));
            }
            exp.setPadding(6);
            parties.addCell(exp);

            PdfPCell dest = new PdfPCell();
            dest.addElement(new Paragraph("DESTINATAIRE", BOLD));
            dest.addElement(new Paragraph("Nom: " + nz(e.getDestNom()), NORMAL));
            if (e.getDestAdresse() != null && !e.getDestAdresse().isBlank())
                dest.addElement(new Paragraph("Adresse: " + nz(e.getDestAdresse()), NORMAL));
            if (e.getDestVille() != null && !e.getDestVille().isBlank())
                dest.addElement(new Paragraph("Subdivision: " + nz(e.getDestVille()), NORMAL));
            if (e.getDestPays() != null && !e.getDestPays().isBlank())
                dest.addElement(new Paragraph("Pays: " + nz(e.getDestPays()), NORMAL));
            dest.addElement(new Paragraph("Tel: " + nz(e.getDestTel()), NORMAL));
            if (destinationLabel != null && !destinationLabel.isBlank()) {
                dest.addElement(new Paragraph("Destination: " + destinationLabel, NORMAL));
            }
            dest.setPadding(6);
            parties.addCell(dest);
            doc.add(parties);
            doc.add(Chunk.NEWLINE);

            // Colis table
            PdfPTable tab = new PdfPTable(5);
            tab.setWidthPercentage(100);
            tab.addCell(cell("#", true));
            tab.addCell(cell("Description", true));
            tab.addCell(cell("Poids (kg)", true));
            tab.addCell(cell("Montant AR", true));
            tab.addCell(cell("Prix TTC", true));
            int i = 1;
            for (Colis c : colis) {
                tab.addCell(cell(String.valueOf(i++), false));
                tab.addCell(cell(nz(c.getDescription()), false));
                tab.addCell(cell(fmt(c.getPoids()), false));
             ///////   BigDecimal arTtc = c.isAccuseReception() ? safe(c.getArMontantTtc()) : BigDecimal.ZERO;
              /////  tab.addCell(cell(fmt(arTtc), false));
             ////   BigDecimal prixTtc = safe(c.getPrixBaseTtc()).add(arTtc);
               //////// tab.addCell(cell(fmt(prixTtc), false));
            }
            doc.add(tab);
            doc.add(Chunk.NEWLINE);

            // Totaux
            PdfPTable totals = new PdfPTable(2);
            totals.setWidthPercentage(60);
            totals.setHorizontalAlignment(Element.ALIGN_RIGHT);
            totals.addCell(cell("TOTAL HT", true));
            totals.addCell(cell(fmt(e.getTotalHt()), false));
            totals.addCell(cell("TOTAL TVA", true));
            totals.addCell(cell(fmt(e.getTotalTva()), false));
            totals.addCell(cell("TOTAL TTC (" + e.getDevise() + ")", true));
            totals.addCell(cell(fmt(e.getTotalTtc()), false));
            doc.add(totals);

            doc.add(Chunk.NEWLINE);
            doc.add(new Paragraph("Signature agent: ____________________    Signature expéditeur: ____________________", NORMAL));

            doc.close();
            return baos.toByteArray();
        } catch (Exception ex) {
            throw new RuntimeException("PDF_ERROR: " + ex.getMessage(), ex);
        }
    }
*/
    private com.lowagie.text.Image loadImage(String path) {
        try {
            if (path == null || path.isBlank()) return null;
            return com.lowagie.text.Image.getInstance(path);
        } catch (Exception ignore) {
            return null;
        }
    }

    private Element capost(Image img) {
        // helper to wrap image as element
        return img;
    }

    private PdfPCell cell(String text, boolean header) {
        PdfPCell c = new PdfPCell(new Phrase(text == null ? "" : text, header ? BOLD : NORMAL));
        c.setPadding(5);
        return c;
    }

    private String nz(String s) { return s == null ? "" : s; }
    private String fmt(BigDecimal b) { return String.format("%.2f", safe(b)); }
    private BigDecimal safe(BigDecimal b) { return b == null ? BigDecimal.ZERO : b; }
    private boolean isBlank(String s) { return s == null || s.isBlank(); }
    private String firstNonBlank(String a, String b) { return !isBlank(a) ? a : (!isBlank(b) ? b : null); }

    public record CompanyInfo(String name, String address, String phones, String website,
                              String emsLogoPath, String camPostLogoPath) {}
}
