package com.campost.dmp.facturation.service;



import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campost.dmp.client.entity.Client;
import com.campost.dmp.client.repository.ClientRepository;
import com.campost.dmp.facturation.entity.BonPriseEnCharge;
import com.campost.dmp.facturation.entity.Facture;
import com.campost.dmp.facturation.entity.LigneBon;
import com.campost.dmp.facturation.entity.LigneFacture;
import com.campost.dmp.facturation.repository.BonPriseEnChargeRepository;
import com.campost.dmp.facturation.repository.FactureRepository;
import com.campost.dmp.referentiel.entity.TarifContrat;
import com.campost.dmp.referentiel.entity.Taux;
import com.campost.dmp.referentiel.entity.Zone;
import com.campost.dmp.referentiel.repository.TarifContratRepository;
import com.campost.dmp.referentiel.repository.TarifZoneRepository;
import com.campost.dmp.referentiel.repository.TauxRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class FacturationService {

    private final BonPriseEnChargeRepository bonRepo;
    private final TarifContratRepository tarifRepo;
    private final FactureRepository factureRepo;
    private final ClientRepository clientRepo;
    private final TauxRepository tauxRepo;

   /* public FacturationService(BonPriseEnChargeRepository bonRepo, TarifContratRepository tarifRepo, FactureRepository factureRepo,
                              ClientRepository clientRepo, TauxRepository tauxRepo) {
        this.bonRepo = bonRepo;
        this.tarifRepo = tarifRepo;
        this.factureRepo = factureRepo;
        this.clientRepo = clientRepo;
        this.tauxRepo = tauxRepo;
    }*/

    @Transactional
    public Facture genererFactureDepuisBon(Long bonId) {
        BonPriseEnCharge bon = bonRepo.findById(bonId).orElseThrow();
        if (bon.getStatut() == BonPriseEnCharge.StatutBon.FACTURE) {
            throw new IllegalStateException("Bon déjà facturé");
        }
        // Déterminer zone index à partir du code de zone (ex: Z3 -> 3), défaut 1
        int zoneIdx = 1;
        Zone dest = bon.getDestinationZone();
        if (dest != null && dest.getCode() != null) {
            String digits = dest.getCode().replaceAll("[^0-9]", "");
            try { if (!digits.isEmpty()) zoneIdx = Integer.parseInt(digits); } catch (NumberFormatException ignored) {}
            if (zoneIdx < 1 || zoneIdx > 7) zoneIdx = 1;
        }

        Facture f = new Facture();
        f.setNumero("F-" + System.currentTimeMillis());
        f.setClientId(bon.getClientId());
        f.setAgenceId(bon.getAgenceId());
        f.setStatut(Facture.StatutFacture.EMISE);

        BigDecimal totalHt = BigDecimal.ZERO;
        for (LigneBon lb : bon.getLignes()) {
            BigDecimal poidsReel = nullSafeBD(lb.getPoidsReel());
            BigDecimal poidsVolum = nullSafeBD(lb.getPoidsVolum());
            BigDecimal poidsBD = poidsReel.compareTo(poidsVolum) >= 0 ? poidsReel : poidsVolum;
            double poids = poidsBD.doubleValue();
            TarifContrat tranche = tarifRepo.findBracket(poids).orElseThrow(() -> new IllegalStateException("Aucune tranche pour poids:" + poids));
            BigDecimal pu = switch (zoneIdx) {
                case 1 -> nullSafeBD(tranche.getZ1());
                case 2 -> nullSafeBD(tranche.getZ2());
                case 3 -> nullSafeBD(tranche.getZ3());
                case 4 -> nullSafeBD(tranche.getZ4());
                case 5 -> nullSafeBD(tranche.getZ5());
                case 6 -> nullSafeBD(tranche.getZ6());
                case 7 -> nullSafeBD(tranche.getZ7());
                default -> BigDecimal.ZERO;
            };
            LigneFacture lf = new LigneFacture();
            lf.setFacture(f);
            lf.setPoidsReel(poidsReel);
            lf.setPoidsVolum(poidsVolum);
            lf.setZoneIndex((byte) zoneIdx);
            lf.setPu(pu);
            lf.setQte(1);
            lf.setAr(lb.getAr());
            lf.setServiceSpecial(lb.getServiceSpecial());
            BigDecimal montant = pu.multiply(BigDecimal.ONE).setScale(2, RoundingMode.HALF_UP);
            lf.setMontant(montant);
            f.getLignes().add(lf);
            totalHt = totalHt.add(montant);
        }
        // Appliquer remise client et TVA si applicable
        BigDecimal totalApresRemise = totalHt;
        Client client = clientRepo.findById(bon.getClientId()).orElse(null);
        if (client != null && client.getRemisePct() != null && client.getRemisePct().compareTo(BigDecimal.ZERO) > 0) {
            BigDecimal remiseFactor = BigDecimal.ONE.subtract(client.getRemisePct().divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
            totalApresRemise = totalHt.multiply(remiseFactor);
        }
        BigDecimal tvaRate = BigDecimal.ZERO;
      /////  boolean appliqueTva = client == null || Boolean.TRUE.equals(client.getAppliqueTva());
       /* if (appliqueTva) {
            // Prendre le premier taux actif libellé TVA, sinon aucun
            for (Taux t : tauxRepo.findAll()) {
                if (Boolean.TRUE.equals(t.getActif()) && t.getLibelle() != null && t.getLibelle().toUpperCase().contains("TVA")) {
                    tvaRate = t.getValeur() == null ? BigDecimal.ZERO : t.getValeur();
                    break;
                }
            }
        }*/
        BigDecimal tva = totalApresRemise.multiply(tvaRate).divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalTtc = totalApresRemise.add(tva).setScale(2, RoundingMode.HALF_UP);

        f.setTotalHt(totalApresRemise.setScale(2, RoundingMode.HALF_UP));
        f.setTva(tva);
        f.setTotalTtc(totalTtc);

        Facture saved = factureRepo.save(f);
        bon.setStatut(BonPriseEnCharge.StatutBon.FACTURE);
        bonRepo.save(bon);
        return saved;
    }

    private BigDecimal nullSafeBD(BigDecimal d) { return d == null ? BigDecimal.ZERO : d; }
}
