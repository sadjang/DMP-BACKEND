package com.campost.dmp.facturation.service;

import org.springframework.stereotype.Service;

import com.campost.dmp.facturation.entity.ServiceSpecial;
import com.campost.dmp.facturation.entity.Services;
import com.campost.dmp.facturation.repository.ServicesRepository;
import com.campost.dmp.referentiel.entity.TarifContrat;
import com.campost.dmp.referentiel.entity.Tarification;
import com.campost.dmp.referentiel.entity.Zone;
import com.campost.dmp.referentiel.repository.TarifContratRepository;
import com.campost.dmp.referentiel.repository.TarifZoneRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service de calcul des envois
 */
@Service
@RequiredArgsConstructor
public class EnvoiCalculationService {
    private final ParametreSystemeService params;
    private final ServiceSpecialAgenceService ssaService;
    private final TarifContratRepository tarifRepo;
    private final TarifZoneRepository tarifZoneRepo;
    private final ZoneRepository zoneRepo;
    private final ServicesRepository servicesRepository;
    private final TarificationEngine tarificationEngine;

    private static final ObjectMapper JSON = new ObjectMapper();

    /**
     * Estime le coût d'un envoi
     *
     * @param codeservicespecial code du service spécial
     * @param tvaActive          TVA active
     * @param remiseType         type de remise
     * @param remiseValeur       valeur de la remise
     * @param items              liste des items
     * @param serviceId          ID du service
     * @return résultat de l'estimation
     */
    public Result estimate(String codeservicespecial, boolean tvaActive, String remiseType, BigDecimal remiseValeur, List<Item> items, Long serviceId) {
        return estimate(codeservicespecial, tvaActive, remiseType, remiseValeur, items, null, serviceId);
    }

    /**
     * Estime le coût d'un envoi
     *
     * @param codeservicespecial code du service spécial
     * @param tvaActive          TVA active
     * @param remiseType         type de remise
     * @param remiseValeur       valeur de la remise
     * @param items              liste des items
     * @param typeColis          type de colis
     * @param serviceId          ID du service
     * @return résultat de l'estimation
     */
    public Result estimate(String codeservicespecial, boolean tvaActive, String remiseType, BigDecimal remiseValeur, List<Item> items, String typeColis, Long serviceId) {
        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("ITEMS_REQUIRED");
        }

        BigDecimal tvaRatePct = new BigDecimal(params.get("TVA_DEFAULT", "19.25"));
        ServiceSpecial ar = null;
        try {
            if (codeservicespecial != null && !codeservicespecial.isBlank()) {
                ar = ssaService.getAR(codeservicespecial);
            }
        } catch (Exception ignored) {}

        Tarification tarification = resolveTarification(serviceId, typeColis);

        List<ResultLine> lines = new ArrayList<>();
        BigDecimal totalHt = BigDecimal.ZERO;
        BigDecimal totalTva = BigDecimal.ZERO;
        BigDecimal totalTtc = BigDecimal.ZERO;

        for (int i = 0; i < items.size(); i++) {
            Item it = items.get(i);
            BigDecimal baseHt = BigDecimal.ZERO;
            double poids = it.poids == null ? 0d : it.poids.doubleValue();
            if (poids <= 0d) {
                throw new IllegalArgumentException("Poids invalide (doit être > 0 g)");
            }
            if (it.zoneId == null) {
                throw new IllegalArgumentException("Zone obligatoire pour la tarification");
            }

            if (tarification != null && Boolean.TRUE.equals(tarification.getActif())
                    && tarification.getAlgorithme() != null && !tarification.getAlgorithme().isBlank()) {
                Map<String, Object> paramsScript = new HashMap<>();
                paramsScript.putAll(parseJsonMapSafe(tarification.getParametre()));
                BigDecimal poidsKg = BigDecimal.valueOf(poids);
                paramsScript.put("poidsKg", poidsKg);
                paramsScript.put("poidsGr", poidsKg.multiply(BigDecimal.valueOf(1000)));
                paramsScript.put("zoneId", it.zoneId);
                paramsScript.put("accuseReception", it.accuseReception != null && it.accuseReception);
                paramsScript.put("tvaActive", tvaActive);
                paramsScript.put("remiseType", remiseType);
                paramsScript.put("remiseValeur", remiseValeur);
                baseHt = nz(tarificationEngine.executer(tarification.getAlgorithme(), paramsScript));
            } else {
                var tranches = tarifZoneRepo.findByZoneIdOrderByPoidsSupDesc(it.zoneId);
                if (tranches != null && !tranches.isEmpty()) {
                    BigDecimal maxKg = tranches.get(0).getPoidsSup();
                    if (BigDecimal.valueOf(poids).compareTo(maxKg) > 0) {
                        throw new IllegalArgumentException("Poids dépasse la limite autorisée pour cette zone (max " + maxKg.stripTrailingZeros().toPlainString() + " kg)");
                    }
                }
                var tz = tarifZoneRepo.findBracket(it.zoneId, poids);
                if (tz != null && !tz.isEmpty()) {
                    baseHt = nz(tz.get(0).getPrix());
                } else {
                    int zoneIdx = resolveZoneIndex(it.zoneId);
                    TarifContrat tranche = tarifRepo.findBracket(poids).orElse(null);
                    if (tranche != null) {
                        baseHt = switch (zoneIdx) {
                            case 1 -> nz(tranche.getZ1());
                            case 2 -> nz(tranche.getZ2());
                            case 3 -> nz(tranche.getZ3());
                            case 4 -> nz(tranche.getZ4());
                            case 5 -> nz(tranche.getZ5());
                            case 6 -> nz(tranche.getZ6());
                            case 7 -> nz(tranche.getZ7());
                            default -> BigDecimal.ZERO;
                        };
                    } else {
                        throw new IllegalArgumentException("Aucune tranche tarifaire définie pour ce poids (zone et contrat)");
                    }
                }
            }

            BigDecimal baseTva = tvaActive
                    ? baseHt.multiply(tvaRatePct).divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;
            BigDecimal baseTtc = baseHt.add(baseTva);

            BigDecimal arHt = BigDecimal.ZERO;
            BigDecimal arTva = BigDecimal.ZERO;
            BigDecimal arTtc = BigDecimal.ZERO;
            if (it.accuseReception != null && it.accuseReception) {
                if (ar != null && ar.getMontantHt() != null) {
                    arHt = ar.getMontantHt();
                    boolean appliqueTva = false;
                    arTva = (tvaActive && appliqueTva)
                            ? arHt.multiply(tvaRatePct).divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP)
                            : BigDecimal.ZERO;
                    arTtc = arHt.add(arTva);
                }
            }

            BigDecimal lineHt = baseHt.add(arHt).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTva = baseTva.add(arTva).setScale(2, RoundingMode.HALF_UP);
            BigDecimal lineTtc = baseTtc.add(arTtc).setScale(2, RoundingMode.HALF_UP);

            totalHt = totalHt.add(lineHt);
            totalTva = totalTva.add(lineTva);
            totalTtc = totalTtc.add(lineTtc);

            ResultLine rl = new ResultLine();
            rl.index = i + 1;
            rl.baseHt = baseHt.setScale(2, RoundingMode.HALF_UP);
            rl.baseTva = baseTva.setScale(2, RoundingMode.HALF_UP);
            rl.baseTtc = baseTtc.setScale(2, RoundingMode.HALF_UP);
            rl.arHt = arHt.setScale(2, RoundingMode.HALF_UP);
            rl.arTva = arTva.setScale(2, RoundingMode.HALF_UP);
            rl.arTtc = arTtc.setScale(2, RoundingMode.HALF_UP);
            rl.totalHt = lineHt;
            rl.totalTva = lineTva;
            rl.totalTtc = lineTtc;
            lines.add(rl);
        }

        if (remiseType != null && remiseValeur != null && remiseValeur.compareTo(BigDecimal.ZERO) > 0) {
            if ("PCT".equalsIgnoreCase(remiseType)) {
                BigDecimal factor = BigDecimal.ONE.subtract(remiseValeur.divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP));
                BigDecimal htAvant = totalHt;
                totalHt = htAvant.multiply(factor);
                BigDecimal tvaAvant = tvaActive ? totalHt.multiply(tvaRatePct).divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                totalTva = tvaAvant;
                totalTtc = totalHt.add(totalTva);
            } else if ("FIXE".equalsIgnoreCase(remiseType)) {
                BigDecimal htAvant = totalHt;
                totalHt = htAvant.subtract(remiseValeur).max(BigDecimal.ZERO);
                BigDecimal tvaAvant = tvaActive ? totalHt.multiply(tvaRatePct).divide(BigDecimal.valueOf(100), 6, RoundingMode.HALF_UP) : BigDecimal.ZERO;
                totalTva = tvaAvant;
                totalTtc = totalHt.add(totalTva);
            }
        }

        Result r = new Result();
        r.lines = lines;
        r.totalHt = totalHt.setScale(2, RoundingMode.HALF_UP);
        r.totalTva = totalTva.setScale(2, RoundingMode.HALF_UP);
        r.totalTtc = totalTtc.setScale(2, RoundingMode.HALF_UP);
        r.tvaRatePct = tvaActive ? tvaRatePct : BigDecimal.ZERO;
        return r;
    }

    private Tarification resolveTarification(Long serviceId, String typeColis) {
        try {
            Services s = null;
            if (serviceId != null) {
                s = servicesRepository.findById(serviceId).orElse(null);
            }
            if (s == null && typeColis != null && !typeColis.isBlank()) {
                s = servicesRepository.findByCode(typeColis.trim().toUpperCase()).orElse(null);
            }
            return s == null ? null : s.getTarification();
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, Object> parseJsonMapSafe(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return JSON.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    private int resolveZoneIndex(Long zoneId) {
        int zoneIdx = 1;
        if (zoneId == null) return zoneIdx;
        Zone z = zoneRepo.findById(zoneId).orElse(null);
        if (z != null && z.getCode() != null) {
            String digits = z.getCode().replaceAll("[^0-9]", "");
            try { if (!digits.isEmpty()) zoneIdx = Integer.parseInt(digits); } catch (NumberFormatException ignored) {}
            if (zoneIdx < 1 || zoneIdx > 7) zoneIdx = 1;
            if ((digits == null || digits.isEmpty()) && z.getLibelle() != null) {
                String d2 = z.getLibelle().replaceAll("[^0-9]", "");
                try { if (!d2.isEmpty()) zoneIdx = Integer.parseInt(d2); } catch (NumberFormatException ignored) {}
                if (zoneIdx < 1 || zoneIdx > 7) zoneIdx = 1;
            }
        }
        return zoneIdx;
    }

    private BigDecimal nz(BigDecimal v) { return v == null ? BigDecimal.ZERO : v; }

    public static class Item {
        public BigDecimal poids;
        public String description;
        public Boolean accuseReception;
        public Long zoneId; // destination (zone), utilisé pour la tarification par destination
    }

    public static class ResultLine {
        public int index;
        public BigDecimal baseHt;
        public BigDecimal baseTva;
        public BigDecimal baseTtc;
        public BigDecimal arHt;
        public BigDecimal arTva;
        public BigDecimal arTtc;
        public BigDecimal totalHt;
        public BigDecimal totalTva;
        public BigDecimal totalTtc;
    }

    public static class Result {
        public List<ResultLine> lines;
        public BigDecimal totalHt;
        public BigDecimal totalTva;
        public BigDecimal totalTtc;
        public BigDecimal tvaRatePct;
    }
}