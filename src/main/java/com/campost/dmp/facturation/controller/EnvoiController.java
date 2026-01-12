package com.campost.dmp.facturation.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.util.MultiValueMap;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageImpl;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.client.entity.Client;
import com.campost.dmp.client.repository.ClientRepository;

import com.campost.dmp.facturation.entity.Colis;
import com.campost.dmp.facturation.entity.Envoi;
import com.campost.dmp.facturation.entity.EnvoiPaiement;
import com.campost.dmp.facturation.repository.ColisRepository;
import com.campost.dmp.facturation.repository.EnvoiPaiementRepository;
import com.campost.dmp.facturation.repository.EnvoiRepository;
import com.campost.dmp.facturation.repository.GlobalStats;
import com.campost.dmp.facturation.repository.MonthlyStats;
import com.campost.dmp.facturation.service.EnvoiCalculationService;
import com.campost.dmp.facturation.service.ParametreSystemeService;
import com.campost.dmp.facturation.service.PdfReceiptService;
import com.campost.dmp.referentiel.entity.Agence;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.RegionRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;
import com.campost.dmp.security.entity.UserScopeContext;
import com.campost.dmp.security.service.Scope;
import com.campost.dmp.security.service.SecurityScopeResolver;
import com.campost.dmp.security.service.UserContext;
import com.fasterxml.jackson.annotation.JsonAlias;
import com.lowagie.text.Document;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.pdf.PdfWriter;
import com.lowagie.text.pdf.Barcode128;
import java.io.ByteArrayOutputStream;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/envois")
@RequiredArgsConstructor
public class EnvoiController {
	private static final Logger log = LoggerFactory.getLogger(EnvoiController.class);

	private final EnvoiRepository envoiRepo;
	private final ColisRepository colisRepo;
	private final EnvoiCalculationService calcService;
	//private final NumeroEnvoiService numeroService;
	private final EnvoiPaiementRepository paiementRepo;
	private final PdfReceiptService pdfService;
	private final ParametreSystemeService paramService;
	private final AgenceRepository agenceRepo;
	private final RegionRepository regionRepo;
	 
	private final ClientRepository clientRepo;
	private final ZoneRepository zoneRepo;

	/*
	 * public EnvoiController(EnvoiRepository envoiRepo, ColisRepository colisRepo,
	 * EnvoiCalculationService calcService, NumeroEnvoiService numeroService,
	 * EnvoiPaiementRepository paiementRepo, PdfReceiptService pdfService,
	 * ParametreSystemeService paramService, AgenceRepository agenceRepo,
	 * ClientRepository clientRepo, ZoneRepository zoneRepo) { this.envoiRepo =
	 * envoiRepo; this.colisRepo = colisRepo; this.calcService = calcService;
	 * this.numeroService = numeroService; this.paiementRepo = paiementRepo;
	 * this.pdfService = pdfService; this.paramService = paramService;
	 * this.agenceRepo = agenceRepo; this.clientRepo = clientRepo; this.zoneRepo =
	 * zoneRepo; }
	 */

	public static class StatsFacturationAgenceRow {
		public String region;
		public String agenceCode;
		public String agenceNom;
		public String clientType;
		public String clientCode;
		public String clientNom;
		public String month;
		public long nbNational;
		public long nbInternational;
		public java.math.BigDecimal poidsTotal;
		public java.math.BigDecimal totalTtc;
	}

	/*
	 * @GetMapping("/stats/facturation/agences") public ResponseEntity<?>
	 * statsFacturationAgences(@RequestParam String month,
	 * 
	 * @RequestParam(name = "typeClient", required = false) String typeClient) {
	 * LocalDate first = LocalDate.parse(month + "-01"); LocalDate last =
	 * first.withDayOfMonth(first.lengthOfMonth()); java.sql.Timestamp df =
	 * java.sql.Timestamp.from(first.atStartOfDay().toInstant(java.time.ZoneOffset.
	 * UTC)); java.sql.Timestamp dt =
	 * java.sql.Timestamp.from(last.plusDays(1).atStartOfDay().toInstant(java.time.
	 * ZoneOffset.UTC));
	 * 
	 * //var rows = envoiRepo.findFacturationStatsAgence(df, dt, typeClient);
	 * Instant dateFromInstant = df.toInstant(); Instant dateToInstant =
	 * dt.toInstant();
	 * 
	 * var rows = envoiRepo.findFacturationStatsAgence(dateFromInstant,
	 * dateToInstant, typeClient);
	 * 
	 * 
	 * java.util.List<StatsFacturationAgenceRow> out = new java.util.ArrayList<>();
	 * java.util.Map<String, java.math.BigDecimal> totalParAgence = new
	 * java.util.LinkedHashMap<>(); java.util.Map<String, java.math.BigDecimal>
	 * totalParRegion = new java.util.LinkedHashMap<>();
	 * 
	 * for (Object[] r : rows) { StatsFacturationAgenceRow l = new
	 * StatsFacturationAgenceRow(); l.region = java.util.Objects.toString(r[0], "");
	 * l.agenceCode = java.util.Objects.toString(r[1], ""); l.agenceNom =
	 * java.util.Objects.toString(r[2], ""); l.clientType =
	 * java.util.Objects.toString(r[3], ""); l.clientCode =
	 * java.util.Objects.toString(r[4], ""); l.clientNom =
	 * java.util.Objects.toString(r[5], ""); l.month =
	 * java.util.Objects.toString(r[6], ""); l.nbNational = r[7] == null ? 0L :
	 * ((Number) r[7]).longValue(); l.nbInternational = r[8] == null ? 0L :
	 * ((Number) r[8]).longValue(); l.poidsTotal = r[9] == null ?
	 * java.math.BigDecimal.ZERO : new java.math.BigDecimal(((Number)
	 * r[9]).toString()); l.totalTtc = r[10] == null ? java.math.BigDecimal.ZERO :
	 * (java.math.BigDecimal) r[10]; out.add(l);
	 * 
	 * String agenceKey = l.region + "|" + l.agenceCode;
	 * totalParAgence.merge(agenceKey, l.totalTtc, java.math.BigDecimal::add);
	 * totalParRegion.merge(l.region, l.totalTtc, java.math.BigDecimal::add); }
	 * 
	 * java.util.Map<String, Object> resp = new java.util.LinkedHashMap<>();
	 * resp.put("rows", out); resp.put("totalParAgence", totalParAgence);
	 * resp.put("totalParRegion", totalParRegion); return ResponseEntity.ok(resp); }
	 */

/*	@PostMapping(consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
	@Transactional
	public ResponseEntity<?> creerForm(@RequestParam MultiValueMap<String, String> form, HttpServletRequest request) {
		// Mapper form-data vers CreatePayload en tolérant plusieurs synonymes
		CreatePayload p = new CreatePayload();
		try {
			p.agenceId = tryLong(form, "agenceId", "agence_id");
			p.tvaActive = tryBool(form, "tvaActive", "tva", "tva_active");
			p.remiseType = first(form, "remiseType", "remise_type");
			p.remiseValeur = tryBig(form, "remiseValeur", "remise_valeur");

			// Expediteur / sender (supporte aussi clés imbriquées pointées et bracketées)
			p.expedNom = first(form, "expedNom", "expediteurNom", "senderName", "expediteur.nom", "sender.name",
					"expediteur[nom]", "sender[name]");
			p.expedAdresse = first(form, "expedAdresse", "expediteurAdresse", "senderAddress", "expediteur.adresse",
					"sender.address", "expediteur[adresse]", "sender[address]");
			p.expedVille = first(form, "expedVille", "expediteurVille", "expedSubdivision", "senderCity",
					"senderSubdivision", "expediteur.ville", "sender.city", "expediteur[ville]", "sender[city]");
			p.expedPays = first(form, "expedPays", "expediteurPays", "senderCountry", "expediteur.pays",
					"sender.country", "expediteur[pays]", "sender[country]");
			p.expedTel = first(form, "expedTel", "expediteurTel", "senderPhone", "expediteur.tel", "sender.phone",
					"expediteur[tel]", "sender[phone]");
			p.expedEmail = first(form, "expedEmail", "expediteurEmail", "senderEmail", "expediteur.email",
					"sender.email", "expediteur[email]", "sender[email]");
			p.deposantNom = first(form, "deposantNom");
			p.deposantCni = first(form, "deposantCni");

			// Destinataire / receiver (supporte aussi clés imbriquées pointées et
			// bracketées)
			p.destNom = first(form, "destNom", "destinataireNom", "receiverName", "destinataire.nom", "receiver.name",
					"destinataire[nom]", "receiver[name]");
			p.destAdresse = first(form, "destAdresse", "destinataireAdresse", "receiverAddress", "destinataire.adresse",
					"receiver.address", "destinataire[adresse]", "receiver[address]");
			p.destVille = first(form, "destVille", "destinataireVille", "destSubdivision", "receiverCity",
					"receiverSubdivision", "destinataire.ville", "receiver.city", "destinataire[ville]",
					"receiver[city]");
			p.destPays = first(form, "destPays", "destinatairePays", "receiverCountry", "destinataire.pays",
					"receiver.country", "destinataire[pays]", "receiver[country]");
			p.destTel = first(form, "destTel", "destinataireTel", "receiverPhone", "destinataire.tel", "receiver.phone",
					"destinataire[tel]", "receiver[phone]");
			p.typeEnvoi = first(form, "typeEnvoi", "type_envoi");
			p.numeroEnvoi = first(form, "numeroEnvoi", "numero_envoi");

			// Colis: on supporte une seule ligne via paramètres simples
			// (poids/description/ar/zone)
			// ou plusieurs lignes indexées (poids[0], zone[0], ...)
			java.util.List<Item> items = new java.util.ArrayList<>();
			if (form.containsKey("poids") || form.containsKey("poidsGr") || form.containsKey("zone")
					|| form.containsKey("zoneId")) {
				Item it = new Item();
				it.poids = tryBig(form, "poidsGr", "poids", "poids_grammes");
				it.description = first(form, "description", "libelle");
				it.accuseReception = tryBool(form, "ar", "accuseReception", "accuse_reception");
				Long zid = tryLong(form, "zone", "zoneId", "zone_id");
				it.zoneId = zid;
				items.add(it);
			} else if (form.containsKey("poids[0]") || form.containsKey("poidsGr[0]") || form.containsKey("zone[0]")
					|| form.containsKey("zoneId[0]")) {
				for (int i = 0; i < 50; i++) {
					String idx = "[" + i + "]";
					String pv = first(form, "poidsGr" + idx, "poids" + idx);
					String zv = first(form, "zone" + idx, "zoneId" + idx, "zone_id" + idx);
					String dv = first(form, "description" + idx, "libelle" + idx);
					if (pv == null && zv == null && dv == null)
						break;
					Item it = new Item();
					it.poids = tryBigRaw(pv);
					it.description = dv;
					it.accuseReception = tryBool(form, "ar" + idx, "accuseReception" + idx, "accuse_reception" + idx);
					it.zoneId = tryLongRaw(zv);
					items.add(it);
				}
			}
			p.items = items;
		} catch (Exception ignored) {
		}

		return creer(p, request);
	}
*/
	@GetMapping("/{id}")
	public ResponseEntity<?> getOne(@PathVariable Long id, HttpServletRequest request) {
		return envoiRepo.findById(id).map(e -> {
			try {
				Object uo = request.getAttribute("auth.user");
				if (uo instanceof Utilisateur u && u.getClientId() != null) {
					// if (e.getClientId() == null || !u.getClientId().equals(e.getClientId())) {
					if (e.getClient().getId() == null || !u.getClientId().equals(e.getClient().getId())) {
						return ResponseEntity.status(403).body(java.util.Map.of("error", "ACCESS_DENIED"));
					}
				}
			} catch (Exception ignored) {
			}
			java.util.Map<String, Object> dto = new java.util.HashMap<>();
			dto.put("id", e.getId());
			dto.put("numeroEnvoi", e.getNumeroEnvoi());
			// dto.put("clientId", e.getClientId());
			dto.put("clientId", e.getClient().getId());

			dto.put("agenceId", e.getAgence().getId());
			dto.put("dateDepot", e.getDateDepot());
			dto.put("statut", e.getStatut());
			dto.put("totalHt", e.getTotalHt());
			dto.put("totalTva", e.getTotalTva());
			dto.put("totalTtc", e.getTotalTtc());
			dto.put("devise", e.getDevise());
			/////dto.put("expedNom", e.getExpedNom());
			dto.put("expedAdresse", e.getExpedAdresse());
			dto.put("expedVille", e.getExpedVille());
			dto.put("expedPays", e.getExpedPays());
			dto.put("expedTel", e.getExpedTel());
			dto.put("expedEmail", e.getExpedEmail());
			dto.put("deposantNom", e.getDeposantNom());
			dto.put("deposantCni", e.getDeposantCni());
			dto.put("destNom", e.getDestNom());
			dto.put("destAdresse", e.getDestAdresse());
			dto.put("destVille", e.getDestVille());
			dto.put("destPays", e.getDestPays());
			dto.put("destTel", e.getDestTel());
			java.util.List<java.util.Map<String, Object>> items = new java.util.ArrayList<>();
			/*for (Colis c : colisRepo.findByEnvoi_Id(e.getId())) {
				java.util.Map<String, Object> it = new java.util.HashMap<>();
				it.put("poidsKg", c.getPoids());
				it.put("description", c.getDescription());
				it.put("accuseReception", c.isAccuseReception());
				it.put("zoneId", c.getZoneId());
				items.add(it);
			}*/
			dto.put("items", items);
			// compat portail: fournir aussi 'colis'
			dto.put("colis", items);
			// destinationLabel: zone - pays - subdivision (ville)
			try {
				String destination = null;
				/////String pays = e.getDestPays();
				String subdivision = e.getDestVille();
				String zoneLabel = null;
				java.util.List<Colis> lc = colisRepo.findByEnvoi_Id(e.getId());
				/*if (!lc.isEmpty()) {
					Long zid = null;
					for (Colis c : lc) {
						if (c.getZoneId() != null) {
							zid = c.getZoneId();
							break;
						}
					}
					if (zid != null) {
						var zopt = zoneRepo.findById(zid);
						if (zopt.isPresent()) {
							var z = zopt.get();
							String code = z.getCode() != null ? z.getCode().trim() : "";
							String lib = z.getLibelle() != null ? z.getLibelle().trim() : "";
							zoneLabel = (code.isEmpty() ? lib : (lib.isEmpty() ? code : code + " - " + lib));
						}
					}
				}
				java.util.List<String> parts = new java.util.ArrayList<>();
				if (zoneLabel != null && !zoneLabel.isBlank())
					parts.add(zoneLabel);
				if (pays != null && !pays.isBlank())
					parts.add(pays);
				if (subdivision != null && !subdivision.isBlank())
					parts.add(subdivision);
				if (!parts.isEmpty())
					destination = String.join(" - ", parts);
				dto.put("destinationLabel", destination);*/
			} catch (Exception ignored) {
			}
			return ResponseEntity.ok(dto);
		}).orElseGet(() -> ResponseEntity.notFound().build());
	}

	@GetMapping("/destination-label")
	public ResponseEntity<?> destinationLabel(@RequestParam(name = "zoneId", required = false) Long zoneId,
			@RequestParam(name = "pays", required = false) String pays,
			@RequestParam(name = "subdivision", required = false) String subdivision) {
		try {
			String zoneLabel = null;
			if (zoneId != null) {
				var zopt = zoneRepo.findById(zoneId);
				if (zopt.isPresent()) {
					var z = zopt.get();
					String code = z.getCode() != null ? z.getCode().trim() : "";
					String lib = z.getLibelle() != null ? z.getLibelle().trim() : "";
					zoneLabel = (code.isEmpty() ? lib : (lib.isEmpty() ? code : code + " - " + lib));
				}
			}
			java.util.List<String> parts = new java.util.ArrayList<>();
			if (zoneLabel != null && !zoneLabel.isBlank())
				parts.add(zoneLabel);
			if (pays != null && !pays.isBlank())
				parts.add(pays.trim());
			if (subdivision != null && !subdivision.isBlank())
				parts.add(subdivision.trim());
			String label = parts.isEmpty() ? null : String.join(" - ", parts);
			return ResponseEntity.ok(java.util.Map.of("destinationLabel", label));
		} catch (Exception e) {
			return ResponseEntity.badRequest().body(java.util.Map.of("error", "DEST_LABEL_ERROR"));
		}
	}

	private boolean isAuthenticated(Authentication authentication) {
		return authentication != null && authentication.isAuthenticated();
	}

/*	@GetMapping
    public ResponseEntity<Page<?>> list(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "statut", required = false) String statut,
            @RequestParam(name = "agenceId", required = false) Long agenceId,
            @RequestParam(name = "clientId", required = false) Long clientId,
            @RequestParam(name = "typeClient", required = false) String typeClient,
            @RequestParam(name = "dateFrom", required = false) String dateFrom,
            @RequestParam(name = "dateTo", required = false) String dateTo,
            @RequestParam(name = "montantMin", required = false) java.math.BigDecimal montantMin,
            @RequestParam(name = "montantMax", required = false) java.math.BigDecimal montantMax,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "sort", required = false) String sort,
            HttpServletRequest request,
            Authentication authentication) {
    	if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
    	
    	// 1. Récupérer le principal Spring Security
    	Object principal = authentication.getPrincipal();
    	// =============================
        // ✅ 1. Résolution du contexte utilisateur
        // =============================
        UserScopeContext ctx = SecurityScopeResolver.resolve(
                authentication.getPrincipal(),
                agenceRepo,
                regionRepo
        );

     // Récupération des infos selon le scope
        Long userId = ctx.getUserId();
        Long createdBy = ctx.getCreatedBy();
        agenceId = (ctx.getAgenceId() != null) ? ctx.getAgenceId() : agenceId;
        List<Long> agenceIdsRegion = ctx.getAgenceIdsRegion();
        clientId = (ctx.getClientId() != null) ? ctx.getClientId() : clientId;
    	 
    	System.out.println("===== PARAMÈTRES DE RECHERCHE =====");
    	System.out.println("q           = " + q);
    	System.out.println("statut      = " + statut);
    	System.out.println("agenceId    = " + agenceId);
    	System.out.println("clientId    = " + clientId);
    	System.out.println("typeClient  = " + typeClient);
    	System.out.println("dateFrom    = " + dateFrom);
    	System.out.println("dateTo      = " + dateTo);
    	System.out.println("montantMin  = " + montantMin);
    	System.out.println("montantMax  = " + montantMax);
    	System.out.println("page        = " + page);
    	System.out.println("size        = " + size);
    	System.out.println("sort        = " + sort);
    	System.out.println("==================================");

        Sort s = (sort == null || sort.isBlank())
                ? Sort.by(Sort.Direction.DESC, "dateDepot")
                : Sort.by(sort.startsWith("-") ? Sort.Direction.DESC : Sort.Direction.ASC,
                sort.replaceFirst("^[+-]", ""));
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 200), s);
        java.time.Instant df = null;
        java.time.Instant dt = null;
        try { if (dateFrom != null && !dateFrom.isBlank()) df = java.time.Instant.parse(dateFrom); } catch (Exception ignored) {}
        try { if (dateTo != null && !dateTo.isBlank()) dt = java.time.Instant.parse(dateTo); } catch (Exception ignored) {}
       ///// Page<Envoi> res = envoiRepo.search(q, statut, agenceId, clientId, typeClient, df, dt, montantMin, montantMax, pageable);
      ///  EnumTypeClient typeEnum = "OCCASIONNEL".equals(typeClient) ? EnumTypeClient.OCCASIONNEL : EnumTypeClient.CONTRAT;
        Instant dateFromInstant = (dateFrom != null) ? Instant.parse(dateFrom) : null;
        Instant dateToInstant = (dateTo != null) ? Instant.parse(dateTo) : null;

       Page<Envoi> res = envoiRepo.search(q, statut, agenceId,userId, clientId, typeClient, dateFromInstant, dateToInstant, montantMin, montantMax, pageable);

        java.util.List<Envoi> content = res.getContent();
        java.util.List<Long> ids = new java.util.ArrayList<>();
        java.util.Set<Long> agenceIds = new java.util.HashSet<>();
        java.util.Set<Long> clientIds = new java.util.HashSet<>();
        for (Envoi e : content) {
            if (e.getId() != null) ids.add(e.getId());
            if (e.getAgence().getId() != null) agenceIds.add(e.getAgence().getId());
            //if (e.getClientId() != null) clientIds.add(e.getClientId());
            if (e. getClient().getId() != null) clientIds.add(e. getClient().getId());
           
        }
        // Batch: agences et clients
        java.util.Map<Long, String> agenceMap = new java.util.HashMap<>();
        for (var a : agenceRepo.findAllById(agenceIds)) {
            String label = (a.getCode() != null ? a.getCode() : "");
            if (a.getDesignation() != null && !a.getDesignation().isBlank()) label = (label.isEmpty() ? a.getDesignation() : label + " - " + a.getDesignation());
            agenceMap.put(a.getId(), label);
        }
        java.util.Map<Long, String> clientMap = new java.util.HashMap<>();
        for (var c : clientRepo.findAllById(clientIds)) {
            String label = (c.getCode() != null ? c.getCode() : "");
            if (c.getRaisonSociale() != null && !c.getRaisonSociale().isBlank()) label = (label.isEmpty() ? c.getRaisonSociale() : (label + " " + c.getRaisonSociale()));
            clientMap.put(c.getId(), label);
        }
        // Somme des poids
        java.util.Map<Long, java.math.BigDecimal> poidsMap = new java.util.HashMap<>();
        if (!ids.isEmpty()) {
            for (Object[] row : colisRepo.sumPoidsByEnvoiIds(ids)) {
                Long envoiId = (Long) row[0];
                java.math.BigDecimal sum = (java.math.BigDecimal) row[1];
                poidsMap.put(envoiId, sum);
            }
        }
        // Mapper DTO
        java.util.List<EnvoiListRow> rows = new java.util.ArrayList<>();
        for (Envoi e : content) {
            EnvoiListRow r = new EnvoiListRow();
            r.id = e.getId();
            r.numeroEnvoi = e.getNumeroEnvoi();
            r.dateDepot = e.getDateDepot();
            r.statut = e.getStatut();
            r.totalHt = e.getTotalHt();
            r.totalTva = e.getTotalTva();
            r.totalTtc = e.getTotalTtc();
           /// r.expedNom = e.getExpedNom();
            r.destNom = e.getDestNom();
            r.destVille = e.getDestVille();
        ///    r.destPays = e.getDestPays();
            r.agenceNom = e.getAgence().getId() == null ? null : agenceMap.getOrDefault(e.getAgence().getId(), String.valueOf(e.getAgence().getId()));
           // r.clientNom = e.getClientId() == null ? null : clientMap.getOrDefault(e.getClientId(), String.valueOf(e.getClientId()));
            r.clientNom = e.getClient().getId() == null ? null : clientMap.getOrDefault(e.getClient().getId(), String.valueOf(e.getClient().getId()));
            r.poidsTotal = poidsMap.getOrDefault(e.getId(), java.math.BigDecimal.ZERO);
            // Destination: utiliser ville + pays saisis sur l'envoi
            String ville = e.getDestVille();
            ////String pays = e.getDestPays();
            /*String destination = (ville != null && !ville.isBlank() && pays != null && !pays.isBlank()) ? (ville + ", " + pays)
                    : (ville != null && !ville.isBlank()) ? ville
                    : (pays != null && !pays.isBlank()) ? pays : null;*/
          /*  if (destination == null) {
                try {
                    java.util.List<Colis> lc = colisRepo.findByEnvoi_Id(e.getId());
                    /*if (!lc.isEmpty()) {
                        Long zid = lc.get(0).getZoneId();
                        if (zid != null) {
                            var zopt = zoneRepo.findById(zid);
                            if (zopt.isPresent()) {
                                var z = zopt.get();
                                String code = z.getCode() != null ? z.getCode().trim() : "";
                                String lib = z.getLibelle() != null ? z.getLibelle().trim() : "";
                                destination = (code.isEmpty() ? lib : (lib.isEmpty() ? code : code + " - " + lib));
                            }
                        }
                    }*/
              /*  } catch (Exception ignored) {}
            }*/
           /// r.destination = destination;
 /*           rows.add(r);
        }
        PageImpl<EnvoiListRow> pageDto = new PageImpl<>(rows, pageable, res.getTotalElements());
        return ResponseEntity.ok(pageDto);
    }

	@GetMapping("/export-excel")
	public ResponseEntity<byte[]> exportExcel(@RequestParam(name = "q", required = false) String q,
			@RequestParam(name = "statut", required = false) String statut,
			@RequestParam(name = "agenceId", required = false) Long agenceId,
			@RequestParam(name = "clientId", required = false) Long clientId,
			@RequestParam(name = "typeClient", required = false) String typeClient,
			@RequestParam(name = "dateFrom", required = false) String dateFrom,
			@RequestParam(name = "dateTo", required = false) String dateTo,
			@RequestParam(name = "montantMin", required = false) java.math.BigDecimal montantMin,
			@RequestParam(name = "montantMax", required = false) java.math.BigDecimal montantMax,
			@RequestParam(name = "sort", required = false) String sort, HttpServletRequest request) {
		try {
			try {
				Object uo = request.getAttribute("auth.user");
				if (uo instanceof Utilisateur u && u.getClientId() != null) {
					clientId = u.getClientId();
				}
			} catch (Exception ignored) {
			}

			Sort s = (sort == null || sort.isBlank()) ? Sort.by(Sort.Direction.DESC, "dateDepot")
					: Sort.by(sort.startsWith("-") ? Sort.Direction.DESC : Sort.Direction.ASC,
							sort.replaceFirst("^[+-]", ""));
			Pageable pageable = PageRequest.of(0, Integer.MAX_VALUE, s);
			java.time.Instant df = null;
			java.time.Instant dt = null;
			try {
				if (dateFrom != null && !dateFrom.isBlank())
					df = java.time.Instant.parse(dateFrom);
			} catch (Exception ignored) {
			}
			try {
				if (dateTo != null && !dateTo.isBlank())
					dt = java.time.Instant.parse(dateTo);
			} catch (Exception ignored) {
			}

			// Page<Envoi> res = envoiRepo.search(q, statut, agenceId, clientId, typeClient,
			// df, dt, montantMin, montantMax, pageable);
			// EnumTypeClient typeEnum = "OCCASIONNEL".equals(typeClient) ?
			// EnumTypeClient.OCCASIONNEL : EnumTypeClient.CONTRAT;
			Instant dateFromInstant = (dateFrom != null) ? Instant.parse(dateFrom) : null;
			Instant dateToInstant = (dateTo != null) ? Instant.parse(dateTo) : null;

			////// Page<Envoi> res = envoiRepo.search(q, statut, agenceId, clientId,
			////// typeClient, dateFromInstant, dateToInstant, montantMin, montantMax,
			////// pageable);

			/// java.util.List<Envoi> content = res.getContent();

			java.util.List<Long> ids = new java.util.ArrayList<>();
			java.util.Set<Long> agenceIds = new java.util.HashSet<>();
			java.util.Set<Long> clientIds = new java.util.HashSet<>();
			/*
			 * for (Envoi e : content) { if (e.getId() != null) ids.add(e.getId()); if
			 * (e.getAgence().getId() != null) agenceIds.add(e.getAgence().getId()); // if
			 * (e.getClientId() != null) clientIds.add(e.getClientId()); if
			 * (e.getClient().getId() != null) clientIds.add(e.getClient().getId());
			 * 
			 * 
			 * }
			 */

/*			java.util.Map<Long, String> agenceMap = new java.util.HashMap<>();
			for (var a : agenceRepo.findAllById(agenceIds)) {
				String label = (a.getCode() != null ? a.getCode() : "");
				if (a.getDesignation() != null && !a.getDesignation().isBlank())
					label = (label.isEmpty() ? a.getDesignation() : label + " - " + a.getDesignation());
				agenceMap.put(a.getId(), label);
			}
			java.util.Map<Long, String> clientMap = new java.util.HashMap<>();
			for (var c : clientRepo.findAllById(clientIds)) {
				String label = (c.getCode() != null ? c.getCode() : "");
				if (c.getRaisonSociale() != null && !c.getRaisonSociale().isBlank())
					label = (label.isEmpty() ? c.getRaisonSociale() : (label + " " + c.getRaisonSociale()));
				clientMap.put(c.getId(), label);
			}
			java.util.Map<Long, java.math.BigDecimal> poidsMap = new java.util.HashMap<>();
			if (!ids.isEmpty()) {
				for (Object[] row : colisRepo.sumPoidsByEnvoiIds(ids)) {
					Long envoiId = (Long) row[0];
					java.math.BigDecimal sum = (java.math.BigDecimal) row[1];
					poidsMap.put(envoiId, sum);
				}
			}

			Workbook wb = new XSSFWorkbook();
			Sheet sheet = wb.createSheet("Envois");
			int rowIdx = 0;
			Row header = sheet.createRow(rowIdx++);
			String[] headers = new String[] { "Numéro", "Date dépôt", "Agence", "Client", "Destination",
					"Poids total (kg)", "Total HT", "TVA", "Total TTC", "Statut" };
			for (int i = 0; i < headers.length; i++) {
				Cell c = header.createCell(i);
				c.setCellValue(headers[i]);
			}

			/*
			 * for (Envoi e : content) { Row r = sheet.createRow(rowIdx++); int col = 0;
			 * r.createCell(col++).setCellValue(e.getNumeroEnvoi() == null ? "" :
			 * e.getNumeroEnvoi()); r.createCell(col++).setCellValue(e.getDateDepot() ==
			 * null ? "" :
			 * java.time.format.DateTimeFormatter.ISO_INSTANT.format(e.getDateDepot()));
			 * r.createCell(col++).setCellValue(e.getAgence().getId() == null ? "" :
			 * agenceMap.getOrDefault(e.getAgence().getId(),
			 * String.valueOf(e.getAgence().getId()))); //
			 * r.createCell(col++).setCellValue(e.getClientId() == null ? "" :
			 * clientMap.getOrDefault(e.getClientId(), String.valueOf(e.getClientId())));
			 * r.createCell(col++).setCellValue(e. getClient().getId() == null ? "" :
			 * clientMap.getOrDefault(e. getClient().getId(), String.valueOf(e.
			 * getClient().getId())));
			 * 
			 * 
			 * String destination = null; String ville = e.getDestVille(); String pays =
			 * e.getDestPays(); destination = (ville != null && !ville.isBlank() && pays !=
			 * null && !pays.isBlank()) ? (ville + ", " + pays) : (ville != null &&
			 * !ville.isBlank()) ? ville : (pays != null && !pays.isBlank()) ? pays : null;
			 * if (destination == null) { try { java.util.List<Colis> lc =
			 * colisRepo.findByEnvoi_Id(e.getId()); if (!lc.isEmpty()) { Long zid =
			 * lc.get(0).getZoneId(); if (zid != null) { var zopt = zoneRepo.findById(zid);
			 * if (zopt.isPresent()) { var z = zopt.get(); String code = z.getCode() != null
			 * ? z.getCode().trim() : ""; String lib = z.getLibelle() != null ?
			 * z.getLibelle().trim() : ""; destination = (code.isEmpty() ? lib :
			 * (lib.isEmpty() ? code : code + " - " + lib)); } } } } catch (Exception
			 * ignored) {} } r.createCell(col++).setCellValue(destination == null ? "" :
			 * destination);
			 * 
			 * java.math.BigDecimal poids = poidsMap.getOrDefault(e.getId(),
			 * java.math.BigDecimal.ZERO); r.createCell(col++).setCellValue(poids == null ?
			 * 0d : poids.doubleValue()); r.createCell(col++).setCellValue(e.getTotalHt() ==
			 * null ? 0d : e.getTotalHt().doubleValue());
			 * r.createCell(col++).setCellValue(e.getTotalTva() == null ? 0d :
			 * e.getTotalTva().doubleValue());
			 * r.createCell(col++).setCellValue(e.getTotalTtc() == null ? 0d :
			 * e.getTotalTtc().doubleValue());
			 * r.createCell(col++).setCellValue(e.getStatut() == null ? "" : e.getStatut());
			 * }
			 */

	/*		for (int i = 0; i < headers.length; i++) {
				sheet.autoSizeColumn(i);
			}

			ByteArrayOutputStream baos = new ByteArrayOutputStream();
			wb.write(baos);
			wb.close();

			byte[] bytes = baos.toByteArray();
			HttpHeaders headersHttp = new HttpHeaders();
			headersHttp.setContentType(
					MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
			String filename = "envois-" + java.time.LocalDate.now().toString() + ".xlsx";
			headersHttp.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename);
			return ResponseEntity.ok().headers(headersHttp).body(bytes);
		} catch (Exception e) {
			return ResponseEntity.internalServerError().body(null);
		}
	}

	@GetMapping("/stats/monthly")
	public ResponseEntity<?> getMonthlyStats(@RequestParam(name = "clientId", required = false) Long clientId,
			HttpServletRequest request) {
		try {
			// Si utilisateur portail: forcer le clientId depuis le token
			if (clientId == null) {
				try {
					Object uo = request.getAttribute("auth.user");
					if (uo instanceof Utilisateur u && u.getClientId() != null) {
						clientId = u.getClientId();
					}
				} catch (Exception ignored) {
				}
			}

			if (clientId == null) {
				return ResponseEntity.badRequest()
						.body(Map.of("error", "CLIENT_ID_REQUIRED", "message", "clientId manquant"));
			}

			///////// List<Object[]> monthlyRows =
			///////// envoiRepo.findMonthlyStatsByClient(clientId);
			///////// List<Object[]> globalRows =
			///////// envoiRepo.findGlobalStatsByClient(clientId);
			List<GlobalStats> globalRows = envoiRepo.findGlobalStatsByClient(clientId);

			List<Map<String, Object>> monthly = new ArrayList<>();
			/*
			 * for (Object[] row : monthlyRows) { Map<String, Object> m = new HashMap<>();
			 * m.put("month", row[0]); m.put("total", row[1] == null ? 0 : ((Number)
			 * row[1]).intValue()); m.put("livres", row[2] == null ? 0 : ((Number)
			 * row[2]).intValue()); m.put("en_cours", row[3] == null ? 0 : ((Number)
			 * row[3]).intValue()); m.put("en_attente", row[4] == null ? 0 : ((Number)
			 * row[4]).intValue()); monthly.add(m); }
			 */

	/*		Map<String, Object> global = new HashMap<>();
			/*
			 * if (globalRows != null && !globalRows.isEmpty()) { Object[] globalRow =
			 * globalRows.get(0); global.put("total", globalRow[0] == null ? 0 : ((Number)
			 * globalRow[0]).intValue()); global.put("livres", globalRow[1] == null ? 0 :
			 * ((Number) globalRow[1]).intValue()); global.put("en_cours", globalRow[2] ==
			 * null ? 0 : ((Number) globalRow[2]).intValue()); global.put("en_attente",
			 * globalRow[3] == null ? 0 : ((Number) globalRow[3]).intValue()); } else {
			 * global.put("total", 0); global.put("livres", 0); global.put("en_cours", 0);
			 * global.put("en_attente", 0); }
			 */

	/*		if (globalRows != null && !globalRows.isEmpty()) {
				GlobalStats stats = globalRows.get(0);
				global.put("total", stats.getTotalEnvois() != null ? stats.getTotalEnvois().intValue() : 0);
				global.put("livres", stats.getTotalImprimes() != null ? stats.getTotalImprimes().intValue() : 0);
				global.put("en_attente", stats.getTotalEnAttente() != null ? stats.getTotalEnAttente().intValue() : 0);
				global.put("en_cours", stats.getTotalAutres() != null ? stats.getTotalAutres().intValue() : 0);
				global.put("montant_total", stats.getTotalTtc() != null ? stats.getTotalTtc().doubleValue() : 0d);
			} else {
				global.put("total", 0);
				global.put("livres", 0);
				global.put("en_attente", 0);
				global.put("en_cours", 0);
				global.put("montant_total", 0d);
			}

			for (Map.Entry<String, Object> entry : global.entrySet()) {
				System.out.println(entry.getKey() + ": " + entry.getValue());
			}
			System.out.println("----------------------------");

			Map<String, Object> body = new HashMap<>();
			body.put("monthly", monthly);
			body.put("global", global);

			return ResponseEntity.ok(body);
		} catch (Exception e) {
			log.error("Erreur lors de la récupération des statistiques mensuelles", e);
			return ResponseEntity.internalServerError().body(Map.of("error", "STATS_ERROR", "message", e.getMessage()));
		}
	}

	public LocalDateTime parseDateFromString(String dateStr) {
		if (dateStr == null || dateStr.isBlank()) {
			return null;
		}
		try {
			// Parse la chaîne en Instant puis converti en LocalDateTime selon le fuseau
			// système
			Instant instant = Instant.parse(dateStr);
			return instant.atZone(ZoneId.systemDefault()).toLocalDateTime();
		} catch (Exception e) {
			// Gestion d'erreur ou retour null si invalide
			return null;
		}
	}

	@GetMapping("/stats/admin")
	public ResponseEntity<?> getAdminStats(@RequestParam(name = "userId", required = false) Long userId,
			@RequestParam(name = "clientId", required = false) Long clientId,
			@RequestParam(name = "agenceId", required = false) Long agenceId,
			@RequestParam(name = "typeEnvoi", required = false) String typeEnvoi,
			@RequestParam(name = "typeColis", required = false) String typeColis,
			@RequestParam(name = "dateFrom", required = false) String dateFrom,
			@RequestParam(name = "dateTo", required = false) String dateTo) {
		System.out.println("===== PARAMÈTRES REÇUS DANS getAdminStats =====");
		System.out.println("userId   = " + userId);
		System.out.println("agenceId   = " + agenceId);
		System.out.println("typeEnvoi  = " + typeEnvoi);
		System.out.println("typeColis  = " + typeColis);
		System.out.println("dateFrom   = " + dateFrom);
		System.out.println("dateTo     = " + dateTo);
		System.out.println("==============================================");

		try {
			java.sql.Timestamp df = null;
			java.sql.Timestamp dt = null;
			try {
				if (dateFrom != null && !dateFrom.isBlank()) {
					df = java.sql.Timestamp.from(java.time.Instant.parse(dateFrom));
				}
			} catch (Exception ignored) {
			}
			try {
				if (dateTo != null && !dateTo.isBlank()) {
					dt = java.sql.Timestamp.from(java.time.Instant.parse(dateTo));
				}
			} catch (Exception ignored) {
			}

			String serviceIndicator = null;
			if (typeColis != null && !typeColis.isBlank()) {
				serviceIndicator = mapTypeColisToServiceIndicator(typeColis);
			}

			Instant date_From = (df != null) ? df.toInstant() : null;
			Instant date_To = (dt != null) ? dt.toInstant() : null;

			/*
			 * List<MonthlyStats> monthlyRows = envoiRepo.findAdminMonthlyStats( clientId,
			 * agenceId, typeEnvoi, serviceIndicator, date_From, date_To );
			 */

			/*
			 * String pattern = serviceIndicator != null ? serviceIndicator + "%" : null;
			 * 
			 * List<MonthlyStats> monthlyRows = envoiRepo.findAdminMonthlyStats( userId,
			 * agenceId, typeEnvoi, serviceIndicator, pattern, date_From, date_To );
			 */

			/* fait */
/*			String serviceIndicatorPattern = null;

			if (typeEnvoi != null && !typeEnvoi.isBlank()) {
				if ("NATIONAL".equals(typeEnvoi)) {
					serviceIndicatorPattern = "BA%";
				} else if ("INTERNATIONAL".equals(typeEnvoi)) {
					serviceIndicatorPattern = "%";
				}
			}

			Instant from = dateFrom != null ? Instant.parse(dateFrom) : null;
			Instant to = dateTo != null ? Instant.parse(dateTo) : null;
			// userId=null;
			List<MonthlyStats> monthlyRows = envoiRepo.findAdminMonthlyStats(userId, // Long
					clientId, // Long
					agenceId, // Long
					typeEnvoi, // String ("NATIONAL", "INTERNATIONAL", ou null)
					serviceIndicatorPattern, // String ("BA%", "%", ou null)
					from, // Instant
					to // Instant
			);

			// List<Object[]> monthlyRows = envoiRepo.findAdminMonthlyStats(clientId,
			// agenceId, typeEnvoi, serviceIndicator, df, dt);
			// List<Object[]> globalRows = envoiRepo.findAdminGlobalStats(clientId,
			// agenceId, typeEnvoi, serviceIndicator, df, dt);
			/*---------------------------------------------------------------------------------------------------------------------*/
			// Instant dateFromInstant = df.toInstant();
			// Instant dateToInstant = dt.toInstant();
			// Conversion des String en LocalDateTime
			// LocalDateTime dateFromLdt = parseDateFromString(dateFrom);
			// LocalDateTime dateToLdt = parseDateFromString(dateTo);

			// Préparer le pattern pour le serviceIndicator

			/*
			 * if (serviceIndicator != null && !serviceIndicator.isBlank()) {
			 * serviceIndicatorPattern = serviceIndicator + "%"; }
			 */

			// Appel de la fonction JPQL avec LocalDateTime et pattern
			/*
			 * List<Object[]> globalRows = envoiRepo.findAdminGlobalStats( userId, clientId,
			 * agenceId, typeEnvoi, serviceIndicatorPattern, from, to );
			 */
/*			List<GlobalStats> globalRows = envoiRepo.findAdminGlobalStats(userId, clientId, agenceId, typeEnvoi,
					serviceIndicatorPattern, from, to);

			/*
			 * List<Map<String, Object>> monthly = new ArrayList<>(); for (Object[] row :
			 * monthlyRows) { Map<String, Object> m = new HashMap<>(); m.put("month",
			 * row[0]); m.put("total", row[1] == null ? 0 : ((Number) row[1]).intValue());
			 * m.put("imprime", row[2] == null ? 0 : ((Number) row[2]).intValue());
			 * m.put("en_attente", row[3] == null ? 0 : ((Number) row[3]).intValue());
			 * m.put("en_cours", row[4] == null ? 0 : ((Number) row[4]).intValue());
			 * m.put("montant_total", row[5] == null ? 0 : ((Number) row[5]).doubleValue());
			 * monthly.add(m); }
			 */

	/*		List<Map<String, Object>> monthly = new ArrayList<>();

			for (MonthlyStats stats : monthlyRows) {
				Map<String, Object> m = new HashMap<>();

				m.put("year", stats.getYear());
				m.put("month", stats.getMonth());
				m.put("total", stats.getTotal());
				m.put("imprime", stats.getImprime());
				m.put("en_attente", stats.getEnAttente());
				m.put("en_cours", stats.getEnCours());
				m.put("montant_total", stats.getMontantTotal());

				monthly.add(m);
			}
			// afficher le mois
			for (Map<String, Object> m : monthly) {
				System.out.println("Year: " + m.get("year"));
				System.out.println("Month: " + m.get("month"));
				System.out.println("Total: " + m.get("total"));
				System.out.println("Imprimé: " + m.get("imprime"));
				System.out.println("En attente: " + m.get("en_attente"));
				System.out.println("En cours: " + m.get("en_cours"));
				System.out.println("Montant total: " + m.get("montant_total"));
				System.out.println("----------------------------");
			}

			/*
			 * Map<String, Object> global = new HashMap<>(); if (globalRows != null &&
			 * !globalRows.isEmpty()) { Object[] g = globalRows.get(0); global.put("total",
			 * g[0] == null ? 0 : ((Number) g[0]).intValue()); global.put("imprime", g[1] ==
			 * null ? 0 : ((Number) g[1]).intValue()); global.put("en_attente", g[2] == null
			 * ? 0 : ((Number) g[2]).intValue()); global.put("en_cours", g[3] == null ? 0 :
			 * ((Number) g[3]).intValue()); global.put("montant_total", g[4] == null ? 0 :
			 * ((Number) g[4]).doubleValue()); } else { global.put("total", 0);
			 * global.put("imprime", 0); global.put("en_attente", 0); global.put("en_cours",
			 * 0); global.put("montant_total", 0d); }
			 */

	/*		Map<String, Object> global = new HashMap<>();

			if (globalRows != null && !globalRows.isEmpty()) {
				GlobalStats g = globalRows.get(0);

				global.put("total", g.getTotalEnvois() != null ? g.getTotalEnvois() : 0);
				global.put("imprime", g.getTotalImprimes() != null ? g.getTotalImprimes() : 0);
				global.put("en_attente", g.getTotalEnAttente() != null ? g.getTotalEnAttente() : 0);
				global.put("en_cours", g.getTotalAutres() != null ? g.getTotalAutres() : 0);
				global.put("montant_total", g.getTotalTtc() != null ? g.getTotalTtc().doubleValue() : 0d);

			} else {
				global.put("total", 0);
				global.put("imprime", 0);
				global.put("en_attente", 0);
				global.put("en_cours", 0);
				global.put("montant_total", 0d);
			}

// contenu global
			System.out.println("---------------global------------------------");
			System.out.println("Total: " + global.get("total"));
			System.out.println("Imprimé: " + global.get("imprime"));
			System.out.println("En attente: " + global.get("en_attente"));
			System.out.println("En cours: " + global.get("en_cours"));
			System.out.println("Montant total: " + global.get("montant_total"));
			System.out.println("----------------------------");

			Map<String, Object> body = new HashMap<>();
			body.put("monthly", monthly);
			body.put("global", global);
			return ResponseEntity.ok(body);
		} catch (Exception e) {
			log.error("Erreur lors de la récupération des statistiques admin", e);
			return ResponseEntity.internalServerError()
					.body(Map.of("error", "ADMIN_STATS_ERROR", "message", e.getMessage()));
		}
	}

	@PostMapping("/estimer")
	public ResponseEntity<?> estimer(@RequestBody EstimatePayload payload) {
		try {
			var items = new ArrayList<EnvoiCalculationService.Item>();
			if (payload.items != null) {
				for (var it : payload.items) {
					var item = new EnvoiCalculationService.Item();
					// poids envoyé en grammes -> convertir en kilogrammes pour le calcul
					java.math.BigDecimal poidsKg = (it.poids == null) ? java.math.BigDecimal.ZERO
							: it.poids.divide(java.math.BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP);
					item.poids = poidsKg;
					item.description = it.description;
					item.accuseReception = it.accuseReception;
					item.zoneId = it.zoneId;
					items.add(item);
				}
			}
			var r = calcService.estimate(payload.codeServiceSpecial, payload.tvaActive != null && payload.tvaActive,
					payload.remiseType, payload.remiseValeur, items, payload.typeColis, payload.serviceId);
			return ResponseEntity.ok(r);
		} catch (IllegalArgumentException ex) {
			return ResponseEntity.badRequest().body(java.util.Map.of("error", ex.getMessage()));
		}
	}

	@GetMapping("/{id}/barcode")
	public ResponseEntity<?> barcodePdf(@PathVariable Long id) {
		return envoiRepo.findById(id).map(e -> {
			try {
				String numero = e.getNumeroEnvoi();
				if (numero == null || numero.isBlank()) {
					return ResponseEntity.badRequest().body(java.util.Map.of("error", "NUMERO_ENVOI_EMPTY"));
				}

				ByteArrayOutputStream baos = new ByteArrayOutputStream();
				Document doc = new Document(PageSize.A6.rotate());
				PdfWriter writer = PdfWriter.getInstance(doc, baos);
				doc.open();

				Font titleFont = new Font(Font.HELVETICA, 12, Font.BOLD);
				Font normalFont = new Font(Font.HELVETICA, 10, Font.NORMAL);

				doc.add(new Paragraph("N° d'envoi", titleFont));
				doc.add(new Paragraph(numero, normalFont));

				Barcode128 barcode = new Barcode128();
				barcode.setCode(numero);
				barcode.setCodeType(Barcode128.CODE128);
				Image barcodeImage = barcode.createImageWithBarcode(writer.getDirectContent(), null, null);
				barcodeImage.scalePercent(140f);
				barcodeImage.setAlignment(Image.ALIGN_CENTER);
				doc.add(barcodeImage);

				doc.close();

				HttpHeaders headers = new HttpHeaders();
				headers.setContentType(MediaType.APPLICATION_PDF);
				headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=barcode-" + numero + ".pdf");
				return ResponseEntity.ok().headers(headers).body(baos.toByteArray());
			} catch (Exception ex) {
				return ResponseEntity.internalServerError()
						.body(java.util.Map.of("error", "BARCODE_PDF_ERROR", "message", ex.getMessage()));
			}
		}).orElseGet(() -> ResponseEntity.notFound().build());
	}

/*	@PostMapping
	@Transactional
	public ResponseEntity<?> creer(@RequestBody CreatePayload payload, HttpServletRequest request) {
		if (log.isInfoEnabled()) {
			try {
				log.info("CREATE ENVOI payload: agenceId={}, tvaActive={}, remiseType={}, itemsCount={}",
						(payload == null ? null : payload.agenceId), (payload == null ? null : payload.tvaActive),
						(payload == null ? null : payload.remiseType),
						(payload == null || payload.items == null ? 0 : payload.items.size()));
				if (payload != null) {
					log.info(
							"EXP flat: nom={}, adr={}, ville={}, pays={}, tel={}, email={}, deposantNom={}, deposantCni={}",
							payload.expedNom, payload.expedAdresse, payload.expedVille, payload.expedPays,
							payload.expedTel, payload.expedEmail, payload.deposantNom, payload.deposantCni);
					log.info("DEST flat: nom={}, adr={}, ville={}, pays={}, tel={}", payload.destNom,
							payload.destAdresse, payload.destVille, payload.destPays, payload.destTel);
					if (payload.expediteur != null)
						log.info("EXP obj: nom={}, adr={}, ville={}, pays={}, tel={}, email={}, cni={}",
								payload.expediteur.nom, payload.expediteur.adresse, payload.expediteur.ville,
								payload.expediteur.pays, payload.expediteur.tel, payload.expediteur.email,
								payload.expediteur.cni);
					if (payload.destinataire != null)
						log.info("DEST obj: nom={}, adr={}, ville={}, pays={}, tel={}", payload.destinataire.nom,
								payload.destinataire.adresse, payload.destinataire.ville, payload.destinataire.pays,
								payload.destinataire.tel);
				}
			} catch (Exception ignored) {
			}
		}
		// Si utilisateur portail (client), forcer le clientId et préremplir expéditeur
		// depuis l'utilisateur courant si vide
		Long clientIdFromToken = null;
		try {
			Object uo = request.getAttribute("auth.user");
			if (uo instanceof Utilisateur u && u.getClientId() != null) {
				clientIdFromToken = u.getClientId();
				payload.clientId = clientIdFromToken;
				// Préremplir expéditeur depuis l'utilisateur courant si champs vides
				boolean senderEmpty = (payload.expedNom == null && payload.expedAdresse == null
						&& payload.expedVille == null && payload.expedPays == null && payload.expedTel == null
						&& payload.expedEmail == null);
				if (senderEmpty) {
					String nom = (u.getNom() != null ? u.getNom() : "").trim();
					String prenom = (u.getPrenom() != null ? u.getPrenom() : "").trim();
					String fullName = (nom + " " + prenom).trim();
					if (!fullName.isEmpty())
						payload.expedNom = fullName;
					if (payload.expedTel == null)
						payload.expedTel = u.getMatricule() != null ? u.getMatricule() : null; // fallback léger si pas
																								// de tel
				}
			}
		} catch (Exception ignored) {
		}
		// Pré-normaliser destinataire depuis objet imbriqué AVANT la validation
		// obligatoire
		try {
			if (payload != null && payload.destNom == null && payload.destinataire != null) {
				payload.destNom = nz(payload.destinataire.nom);
				payload.destVille = nz(payload.destinataire.ville);
				payload.destPays = nz(payload.destinataire.pays);
				if (payload.destAdresse == null)
					payload.destAdresse = nz(payload.destinataire.adresse);
				if (payload.destTel == null)
					payload.destTel = nz(payload.destinataire.tel);
			}
		} catch (Exception ignored) {
		}
		if (payload == null || payload.agenceId == null) {
			return ResponseEntity.badRequest().body(java.util.Map.of("error", "AGENCE_REQUIRED"));
		}
		if (payload.items == null || payload.items.isEmpty()) {
			return ResponseEntity.badRequest().body(java.util.Map.of("error", "ITEMS_REQUIRED"));
		}
		// Validation destinataire obligatoire pour portail client
		try {
			Object uo = request.getAttribute("auth.user");
			if (uo instanceof Utilisateur u && u.getClientId() != null) {
				if (isBlank(payload.destNom) || isBlank(payload.destPays) || isBlank(payload.destVille)) {
					return ResponseEntity.badRequest().body(java.util.Map.of("error", "DEST_FIELDS_REQUIRED", "message",
							"Veuillez renseigner le nom, la subdivision (ville) et le pays du destinataire"));
				}
			}
		} catch (Exception ignored) {
		}
		// Limitation: clients occasionnels -> 1 colis; clients sous contrat ->
		// multi-colis autorisé
		// Considérer aussi le cas où le clientId est fourni dans le payload (portail)
		boolean isClientPortal = (clientIdFromToken != null) || (payload.clientId != null);
		if (!isClientPortal && payload.items.size() != 1) {
			return ResponseEntity.badRequest().body(java.util.Map.of("error", "ONE_ITEM_REQUIRED"));
		}

		// Vérifier l'existence du client si fourni pour éviter une violation FK
		if (payload.clientId != null) {
			boolean exists = clientRepo.existsById(payload.clientId);
			if (!exists) {
				return ResponseEntity.status(409)
						.body(java.util.Map.of("error", "CLIENT_NOT_FOUND", "clientId", payload.clientId));
			}
		}

		// Normaliser depuis objets imbriqués éventuels
		try {
			if (payload != null && payload.expedNom == null && payload.expediteur != null) {
				payload.expedNom = nz(payload.expediteur.nom);
				payload.expedAdresse = nz(payload.expediteur.adresse);
				payload.expedVille = nz(payload.expediteur.ville);
				payload.expedPays = nz(payload.expediteur.pays);
				payload.expedTel = nz(payload.expediteur.tel);
				if (payload.expedEmail == null)
					payload.expedEmail = nz(payload.expediteur.email);
				if (payload.deposantNom == null)
					payload.deposantNom = nz(payload.expediteur.nom);
				if (payload.deposantCni == null)
					payload.deposantCni = nz(payload.expediteur.cni);
			}
			if (payload != null && payload.destNom == null && payload.destinataire != null) {
				payload.destNom = nz(payload.destinataire.nom);
				payload.destAdresse = nz(payload.destinataire.adresse);
				payload.destVille = nz(payload.destinataire.ville);
				payload.destPays = nz(payload.destinataire.pays);
				payload.destTel = nz(payload.destinataire.tel);
			}
			// Si expéditeur non renseigné, peupler depuis le Client
			if (payload != null
					&& (payload.expedNom == null && payload.expedAdresse == null && payload.expedVille == null
							&& payload.expedPays == null && payload.expedTel == null && payload.expedEmail == null)
					&& payload.clientId != null) {
				clientRepo.findById(payload.clientId).ifPresent(c -> {
					payload.expedNom = (c.getRaisonSociale() != null ? c.getRaisonSociale() : c.getCode());
					payload.expedAdresse = c.getAdresse();
					payload.expedVille = c.getVille();
					payload.expedPays = c.getPays();
					payload.expedTel = c.getTel();
					if (payload.expedEmail == null)
						payload.expedEmail = c.getEmail();
					if (payload.deposantNom == null)
						payload.deposantNom = payload.expedNom;
					if (payload.deposantCni == null)
						payload.deposantCni = null;
				});
			}
		} catch (Exception ignored) {
		}

		// Calculer
		var items = new ArrayList<EnvoiCalculationService.Item>();
		for (var it : payload.items) {
			if (it.zoneId == null) {
				return ResponseEntity.badRequest().body(java.util.Map.of("error", "ZONE_REQUIRED"));
			}
			var item = new EnvoiCalculationService.Item();
			// poids en grammes -> kilogrammes
			java.math.BigDecimal poidsKg = (it.poids == null) ? java.math.BigDecimal.ZERO
					: it.poids.divide(java.math.BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP);
			item.poids = poidsKg;
			item.description = it.description;
			item.accuseReception = it.accuseReception;
			item.zoneId = it.zoneId;
			items.add(item);
		}
		var r = calcService.estimate(payload.codeServiceSpecial, payload.tvaActive != null && payload.tvaActive,
				payload.remiseType, payload.remiseValeur, items, payload.typeColis, payload.serviceId);

		if (r == null || r.lines == null || r.lines.size() != payload.items.size()) {
			return ResponseEntity.badRequest().body(java.util.Map.of("error", "ESTIMATE_LINES_MISMATCH"));
		}

		// Créer envoi : générer le numéro selon le type (national = BA...,
		// international = S10)
		Envoi saved;
		boolean international = payload.typeEnvoi != null && payload.typeEnvoi.equalsIgnoreCase("INTERNATIONAL");
		String numero;
		if (international) {
			String typeColis = payload.typeColis;
			String serviceIndicator = mapTypeColisToServiceIndicator(typeColis);
			numero = numeroService.nextS10(serviceIndicator, "CM");
		} else {
			numero = numeroService.nextNumero();
		}
		if (numero != null && numero.length() > 20)
			numero = numero.substring(0, 20);
		// Fallback destination au moment de la création pour garantir l'affichage
		// ultérieur
		String destVilleIn = trimTo(payload.destVille, 100);
		String destPaysIn = trimTo(payload.destPays, 100);
		if ((destVilleIn == null || destVilleIn.isBlank()) && (destPaysIn == null || destPaysIn.isBlank())) {
			try {
				if (payload.items != null && !payload.items.isEmpty()) {
					Long zid = payload.items.get(0).zoneId;
					if (zid != null) {
						var zopt = zoneRepo.findById(zid);
						if (zopt.isPresent()) {
							var z = zopt.get();
							String code = z.getCode() != null ? z.getCode().trim() : "";
							String lib = z.getLibelle() != null ? z.getLibelle().trim() : "";
							String label = code.isEmpty() ? lib : (lib.isEmpty() ? code : code + " - " + lib);
							// Mettre le label en pays par défaut si rien n'a été saisi
							destPaysIn = trimTo(label, 100);
						}
					}
				}
			} catch (Exception ignored) {
			}
		}
		Client client = new Client();
		client.setId(payload.clientId);

		Agence agence = new Agence();
		agence.setId(payload.agenceId);
		Envoi e = Envoi.builder().numeroEnvoi(numero)
				// .clientId(payload.clientId)
				.client(client)
				// .agenceId(payload.agenceId)
				.agence(agence).dateDepot(java.time.Instant.now()).expedNom(trimTo(payload.expedNom, 150))
				.expedAdresse(trimTo(payload.expedAdresse, 255)).expedVille(trimTo(payload.expedVille, 100))
				.expedPays(trimTo(payload.expedPays, 100)).expedTel(trimTo(payload.expedTel, 64))
				.expedEmail(trimTo(payload.expedEmail, 150)).deposantNom(trimTo(payload.deposantNom, 150))
				.deposantCni(trimTo(payload.deposantCni, 64)).destNom(trimTo(payload.destNom, 150))
				.destAdresse(trimTo(payload.destAdresse, 255)).destVille(destVilleIn).destPays(destPaysIn)
				.destTel(trimTo(payload.destTel, 64)).statut("VALIDE").devise("XAF").totalHt(r.totalHt)
				.totalTva(r.totalTva).totalTtc(r.totalTtc).build();
		saved = envoiRepo.save(e);

		// Enregistrer colis
		List<Colis> toSave = new ArrayList<>();
		for (int i = 0; i < payload.items.size(); i++) {
			var line = r.lines.get(i);
			var src = payload.items.get(i);
			String codeColis = saved.getNumeroEnvoi() + "-" + String.format("%02d", i + 1);
			Colis c = Colis.builder().envoi(saved).codeColis(codeColis)
					// enregistrer en kilogrammes
					.poids(nullSafe((src.poids == null) ? java.math.BigDecimal.ZERO
							: src.poids.divide(java.math.BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP)
									.setScale(3, java.math.RoundingMode.HALF_UP)))
					.description(src.description).zoneId(src.zoneId).prixBaseHt(nullSafe(line.baseHt))
					.prixBaseTva(nullSafe(line.baseTva)).prixBaseTtc(nullSafe(line.baseTtc))
					.accuseReception(Boolean.TRUE.equals(src.accuseReception)).arMontantHt(nullSafe(line.arHt))
					.arMontantTva(nullSafe(line.arTva)).arMontantTtc(nullSafe(line.arTtc)).trackingInterne(codeColis)
					.build();
			toSave.add(c);
		}
		colisRepo.saveAll(toSave);
		return ResponseEntity.ok(saved);
	}
*/
/*	@PutMapping("/{id}")
	@Transactional
	public ResponseEntity<?> update(@PathVariable Long id, @RequestBody CreatePayload payload,
			HttpServletRequest request) {
		if (log.isInfoEnabled()) {
			try {
				log.info("UPDATE ENVOI id={}, agenceId={}, itemsCount={}", id,
						(payload == null ? null : payload.agenceId),
						(payload == null || payload.items == null ? 0 : payload.items.size()));
				if (payload != null) {
					log.info(
							"EXP flat: nom={}, adr={}, ville={}, pays={}, tel={}, email={}, deposantNom={}, deposantCni={}",
							payload.expedNom, payload.expedAdresse, payload.expedVille, payload.expedPays,
							payload.expedTel, payload.expedEmail, payload.deposantNom, payload.deposantCni);
					log.info("DEST flat: nom={}, adr={}, ville={}, pays={}, tel={}", payload.destNom,
							payload.destAdresse, payload.destVille, payload.destPays, payload.destTel);
					if (payload.expediteur != null)
						log.info("EXP obj: nom={}, adr={}, ville={}, pays={}, tel={}, email={}, cni={}",
								payload.expediteur.nom, payload.expediteur.adresse, payload.expediteur.ville,
								payload.expediteur.pays, payload.expediteur.tel, payload.expediteur.email,
								payload.expediteur.cni);
					if (payload.destinataire != null)
						log.info("DEST obj: nom={}, adr={}, ville={}, pays={}, tel={}", payload.destinataire.nom,
								payload.destinataire.adresse, payload.destinataire.ville, payload.destinataire.pays,
								payload.destinataire.tel);
				}
			} catch (Exception ignored) {
			}
		}
		return envoiRepo.findById(id).map(existing -> {
			// Portail client: contrôle d'appartenance
			try {
				Object uo = request.getAttribute("auth.user");
				if (uo instanceof Utilisateur u && u.getClientId() != null) {
					// if (existing.getClientId() == null ||
					// !u.getClientId().equals(existing.getClientId())) {
					if (existing.getClient().getId() == null || !u.getClientId().equals(existing.getClient().getId())) {
						return ResponseEntity.status(403).body(java.util.Map.of("error", "ACCESS_DENIED"));
					}
				}
			} catch (Exception ignored) {
			}

			// Verrou: non modifiable après impression
			if ("IMPRIME".equalsIgnoreCase(existing.getStatut())) {
				return ResponseEntity.status(409)
						.body(java.util.Map.of("error", "LOCKED", "statut", existing.getStatut()));
			}

			if (payload == null) {
				return ResponseEntity.badRequest().body(java.util.Map.of("error", "INVALID_PAYLOAD"));
			}
			// Par défaut, reprendre l'agence existante si non fournie
			if (payload.agenceId == null) {
				payload.agenceId = existing.getAgence().getId();
			}
			if (payload.agenceId == null) {
				return ResponseEntity.badRequest().body(java.util.Map.of("error", "AGENCE_REQUIRED"));
			}
			// Si aucun item n'est fourni, reconstruire depuis les colis existants pour
			// permettre les mises à jour partielles
			if (payload.items == null || payload.items.isEmpty()) {
				java.util.List<Colis> oldColis = colisRepo.findByEnvoi_Id(existing.getId());
				java.util.List<Item> rebuilt = new java.util.ArrayList<>();
				for (Colis c : oldColis) {
					Item it = new Item();
					// Estimation attend des poids en grammes dans le payload -> convertir kg -> g
					java.math.BigDecimal kg = (c.getPoids() == null ? java.math.BigDecimal.ZERO : c.getPoids());
					it.poids = kg.multiply(java.math.BigDecimal.valueOf(1000));
					it.description = c.getDescription();
					it.accuseReception = c.isAccuseReception();
					it.zoneId = c.getZoneId();
					rebuilt.add(it);
				}
				payload.items = rebuilt;
			}
			// Pré-normaliser destinataire depuis objet imbriqué AVANT la validation
			// obligatoire
			try {
				if (payload != null && payload.destNom == null && payload.destinataire != null) {
					payload.destNom = nz(payload.destinataire.nom);
					payload.destVille = nz(payload.destinataire.ville);
					payload.destPays = nz(payload.destinataire.pays);
					if (payload.destAdresse == null)
						payload.destAdresse = nz(payload.destinataire.adresse);
					if (payload.destTel == null)
						payload.destTel = nz(payload.destinataire.tel);
				}
			} catch (Exception ignored) {
			}
			// Validation destinataire obligatoire pour portail client :
			// si le payload ne fournit rien, on retombe sur les valeurs déjà présentes sur
			// l'envoi existant
			try {
				Object uo = request.getAttribute("auth.user");
				if (uo instanceof Utilisateur u && u.getClientId() != null) {
					String effDestNom = isBlank(payload.destNom) ? existing.getDestNom() : payload.destNom;
					String effDestVille = isBlank(payload.destVille) ? existing.getDestVille() : payload.destVille;
					String effDestPays = isBlank(payload.destPays) ? existing.getDestPays() : payload.destPays;
					if (isBlank(effDestNom) || isBlank(effDestPays) || isBlank(effDestVille)) {
						return ResponseEntity.badRequest().body(java.util.Map.of("error", "DEST_FIELDS_REQUIRED",
								"message",
								"Veuillez renseigner le nom, la subdivision (ville) et le pays du destinataire"));
					}
					// Réinjecter les valeurs effectives dans le payload pour la suite du traitement
					payload.destNom = effDestNom;
					payload.destVille = effDestVille;
					payload.destPays = effDestPays;
				}
			} catch (Exception ignored) {
			}

			// Re-estimer
			var items = new ArrayList<EnvoiCalculationService.Item>();
			for (var it : payload.items) {
				if (it.zoneId == null) {
					return ResponseEntity.badRequest().body(java.util.Map.of("error", "ZONE_REQUIRED"));
				}
				var item = new EnvoiCalculationService.Item();
				java.math.BigDecimal poidsKg = (it.poids == null) ? java.math.BigDecimal.ZERO
						: it.poids.divide(java.math.BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP);
				item.poids = poidsKg;
				item.description = it.description;
				item.accuseReception = it.accuseReception;
				item.zoneId = it.zoneId;
				items.add(item);
			}
			var r = calcService.estimate(payload.codeServiceSpecial, payload.tvaActive != null && payload.tvaActive,
					payload.remiseType, payload.remiseValeur, items, payload.typeColis, payload.serviceId);
			if (r == null || r.lines == null || r.lines.size() != payload.items.size()) {
				return ResponseEntity.badRequest().body(java.util.Map.of("error", "ESTIMATE_LINES_MISMATCH"));
			}

			// Mise à jour envoi (ne pas changer le numero)
			// existing.setAgenceId(payload.agenceId);
			existing.getAgence().setId(payload.agenceId);
			existing.setExpedNom(trimTo(payload.expedNom, 150));
			existing.setExpedAdresse(trimTo(payload.expedAdresse, 255));
			existing.setExpedVille(trimTo(payload.expedVille, 100));
			existing.setExpedPays(trimTo(payload.expedPays, 100));
			existing.setExpedTel(trimTo(payload.expedTel, 64));
			existing.setExpedEmail(trimTo(payload.expedEmail, 150));
			existing.setDeposantNom(trimTo(payload.deposantNom, 150));
			existing.setDeposantCni(trimTo(payload.deposantCni, 64));
			// Normaliser depuis objets imbriqués éventuels
			try {
				if (payload != null && existing.getExpedNom() == null && payload.expediteur != null) {
					existing.setExpedNom(trimTo(nz(payload.expediteur.nom), 150));
					existing.setExpedAdresse(trimTo(nz(payload.expediteur.adresse), 255));
					existing.setExpedVille(trimTo(nz(payload.expediteur.ville), 100));
					existing.setExpedPays(trimTo(nz(payload.expediteur.pays), 100));
					existing.setExpedTel(trimTo(nz(payload.expediteur.tel), 64));
					if (existing.getExpedEmail() == null)
						existing.setExpedEmail(trimTo(nz(payload.expediteur.email), 150));
					if (existing.getDeposantNom() == null)
						existing.setDeposantNom(trimTo(nz(payload.expediteur.nom), 150));
					if (existing.getDeposantCni() == null)
						existing.setDeposantCni(trimTo(nz(payload.expediteur.cni), 64));
				}
				// Également, si portail client et expéditeur encore vide, préremplir depuis
				// l'utilisateur courant
				try {
					Object uo2 = request.getAttribute("auth.user");
					if (existing.getExpedNom() == null && uo2 instanceof Utilisateur u2 && u2.getClientId() != null) {
						String nom = (u2.getNom() != null ? u2.getNom() : "").trim();
						String prenom = (u2.getPrenom() != null ? u2.getPrenom() : "").trim();
						String fullName = (nom + " " + prenom).trim();
						if (!fullName.isEmpty())
							existing.setExpedNom(trimTo(fullName, 150));
					}
				} catch (Exception ignored) {
				}
				if (payload != null && existing.getDestNom() == null && payload.destinataire != null) {
					existing.setDestNom(trimTo(nz(payload.destinataire.nom), 150));
					existing.setDestAdresse(trimTo(nz(payload.destinataire.adresse), 255));
					existing.setDestVille(trimTo(nz(payload.destinataire.ville), 100));
					existing.setDestPays(trimTo(nz(payload.destinataire.pays), 100));
					existing.setDestTel(trimTo(nz(payload.destinataire.tel), 64));
				}
				// Si expéditeur toujours vide, peupler depuis le Client lié
				if ((existing.getExpedNom() == null && existing.getExpedAdresse() == null
						&& existing.getExpedVille() == null && existing.getExpedPays() == null
						&& existing.getExpedTel() == null && existing.getExpedEmail() == null)
						// && existing.getClientId() != null) {
						&& existing.getClient().getId() != null) {
					// clientRepo.findById(existing.getClientId()).ifPresent(c -> {
					clientRepo.findById(existing.getClient().getId()).ifPresent(c -> {
						existing.setExpedNom(
								trimTo((c.getRaisonSociale() != null ? c.getRaisonSociale() : c.getCode()), 150));
						existing.setExpedAdresse(trimTo(c.getAdresse(), 255));
						existing.setExpedVille(trimTo(c.getVille(), 100));
						existing.setExpedPays(trimTo(c.getPays(), 100));
						existing.setExpedTel(trimTo(c.getTel(), 64));
						if (existing.getExpedEmail() == null)
							existing.setExpedEmail(trimTo(c.getEmail(), 150));
						if (existing.getDeposantNom() == null)
							existing.setDeposantNom(trimTo(existing.getExpedNom(), 150));
					});
				}
			} catch (Exception ignored) {
			}

			// destination: conserver celles saisies (payload ou existant), sinon fallback
			// comme à la création
			String effDestVille = isBlank(payload.destVille) ? existing.getDestVille() : payload.destVille;
			String effDestPays = isBlank(payload.destPays) ? existing.getDestPays() : payload.destPays;
			String destVilleIn = trimTo(effDestVille, 100);
			String destPaysIn = trimTo(effDestPays, 100);
			if ((destVilleIn == null || destVilleIn.isBlank()) && (destPaysIn == null || destPaysIn.isBlank())) {
				try {
					if (payload.items != null && !payload.items.isEmpty()) {
						Long zid = payload.items.get(0).zoneId;
						if (zid != null) {
							var zopt = zoneRepo.findById(zid);
							if (zopt.isPresent()) {
								var z = zopt.get();
								String code = z.getCode() != null ? z.getCode().trim() : "";
								String lib = z.getLibelle() != null ? z.getLibelle().trim() : "";
								String label = code.isEmpty() ? lib : (lib.isEmpty() ? code : code + " - " + lib);
								destPaysIn = trimTo(label, 100);
							}
						}
					}
				} catch (Exception ignored) {
				}
			}
			existing.setDestNom(trimTo(payload.destNom, 150));
			existing.setDestAdresse(trimTo(payload.destAdresse, 255));
			existing.setDestVille(destVilleIn);
			existing.setDestPays(destPaysIn);
			existing.setDestTel(trimTo(payload.destTel, 64));
			existing.setTotalHt(r.totalHt);
			existing.setTotalTva(r.totalTva);
			existing.setTotalTtc(r.totalTtc);
			envoiRepo.save(existing);

			// Remplacer les colis
			List<Colis> old = colisRepo.findByEnvoi_Id(existing.getId());
			if (!old.isEmpty())
				colisRepo.deleteAll(old);
			List<Colis> toSave = new ArrayList<>();
			for (int i = 0; i < payload.items.size(); i++) {
				var line = r.lines.get(i);
				var src = payload.items.get(i);
				String codeColis = existing.getNumeroEnvoi() + "-" + String.format("%02d", i + 1);
				Colis c = Colis.builder().envoi(existing).codeColis(codeColis).poids(nullSafe((src.poids == null)
						? java.math.BigDecimal.ZERO
						: src.poids.divide(java.math.BigDecimal.valueOf(1000), 6, java.math.RoundingMode.HALF_UP)
								.setScale(3, java.math.RoundingMode.HALF_UP)))
						.description(src.description).zoneId(src.zoneId).prixBaseHt(nullSafe(line.baseHt))
						.prixBaseTva(nullSafe(line.baseTva)).prixBaseTtc(nullSafe(line.baseTtc))
						.accuseReception(Boolean.TRUE.equals(src.accuseReception)).arMontantHt(nullSafe(line.arHt))
						.arMontantTva(nullSafe(line.arTva)).arMontantTtc(nullSafe(line.arTtc))
						.trackingInterne(codeColis).build();
				toSave.add(c);
			}
			colisRepo.saveAll(toSave);
			return ResponseEntity.ok(existing);
		}).orElseGet(() -> ResponseEntity.notFound().build());
	}
*/
	@PostMapping("/{id}/payer")
	public ResponseEntity<?> payer(@PathVariable Long id, @RequestBody PayerPayload payload) {
		if (payload == null || payload.mode == null || payload.mode.isBlank() || payload.montant == null) {
			return ResponseEntity.badRequest().body(java.util.Map.of("error", "INVALID_PAYLOAD"));
		}
		return envoiRepo.findById(id).map(e -> {
			if (!"PAYE".equalsIgnoreCase(e.getStatut())) {
				e.setStatut("PAYE");
				envoiRepo.save(e);
				EnvoiPaiement pay = EnvoiPaiement.builder().envoiId(e.getId()).mode(payload.mode)
						.montant(payload.montant).reference(payload.reference).build();
				paiementRepo.save(pay);
			}
			return ResponseEntity
					.ok(java.util.Map.of("status", "OK", "envoiId", e.getId(), "numeroEnvoi", e.getNumeroEnvoi(),
							"mode", payload.mode, "montant", payload.montant, "reference", payload.reference));
		}).orElseGet(() -> ResponseEntity.notFound().build());
	}

	/*@GetMapping("/{id}/recu")
	public ResponseEntity<?> recu(@PathVariable Long id, HttpServletRequest request) {
		return envoiRepo.findById(id).map(e -> {
			try {
				Object uo = request.getAttribute("auth.user");
				if (uo instanceof Utilisateur u && u.getClientId() != null) {
					// Portail client: ne peut télécharger que ses propres e-bons
					// if (e.getClientId() == null || !u.getClientId().equals(e.getClientId())) {

					if (e.getClient().getId() == null || !u.getClientId().equals(e.getClient().getId())) {

						return ResponseEntity.status(403).body(java.util.Map.of("error", "ACCESS_DENIED", "message",
								"Vous n'avez pas accès à cet e-bon"));
					}
				}
			} catch (Exception ignored) {
			}
			// Verrouiller l'envoi dès l'impression de l'e-bon
			if (!"IMPRIME".equalsIgnoreCase(e.getStatut())) {
				e.setStatut("IMPRIME");
				envoiRepo.save(e);
			}
			java.util.List<Colis> list = colisRepo.findByEnvoi_Id(e.getId());
			var info = new PdfReceiptService.CompanyInfo(paramService.get("COMPANY_NAME", "EMS COURSE CAMEROUN"),
					paramService.get("COMPANY_ADDRESS", "Boulevard du 20 mai,B.P:14411 Yaoundé"),
					paramService.get("COMPANY_PHONES", "+237 222 232 722 , +237 222 50 72 32"),
					paramService.get("COMPANY_WEBSITE", "www.campost.cm"), paramService.get("EMS_LOGO_PATH", ""),
					paramService.get("CAMPOST_LOGO_PATH", ""));
			String agenceLabel = null;
			// if (e.getAgenceId() != null) {
			if (e.getAgence().getId() != null) {
				var agOpt = agenceRepo.findById(e.getAgence().getId());
				if (agOpt.isPresent()) {
					var a = agOpt.get();
					String code = a.getCode() != null ? a.getCode().trim() : "";
					String des = a.getDesignation() != null ? a.getDesignation().trim() : "";
					agenceLabel = (code.isEmpty() ? des : (des.isEmpty() ? code : code + " - " + des));
				}
			}
			// Build destination label: zone - pays - subdivision
			String destinationLabel = null;
			try {
			//	String pays = e.getDestPays();
				String subdivision = e.getDestVille();
				String zoneLabel = null;
				if (!list.isEmpty()) {
					Long zid = null;
					for (Colis c : list) {
						/*if (c.getZoneId() != null) {
							zid = c.getZoneId();
							break;
						}*/
			/*		}
					if (zid != null) {
						var zopt = zoneRepo.findById(zid);
						if (zopt.isPresent()) {
							var z = zopt.get();
							String code = z.getCode() != null ? z.getCode().trim() : "";
							String lib = z.getLibelle() != null ? z.getLibelle().trim() : "";
							zoneLabel = (code.isEmpty() ? lib : (lib.isEmpty() ? code : code + " - " + lib));
						}
					}
				}
				java.util.List<String> parts = new java.util.ArrayList<>();
				if (zoneLabel != null && !zoneLabel.isBlank())
					parts.add(zoneLabel);
				///if (pays != null && !pays.isBlank())
					////parts.add(pays);
				if (subdivision != null && !subdivision.isBlank())
					parts.add(subdivision);
				if (!parts.isEmpty())
					destinationLabel = String.join(" - ", parts);
			} catch (Exception ignored) {
			}
			byte[] pdf = pdfService.build(e, list, info, agenceLabel, destinationLabel);
			HttpHeaders headers = new HttpHeaders();
			headers.setContentType(MediaType.APPLICATION_PDF);
			headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"recu-" + e.getNumeroEnvoi() + ".pdf\"");
			return ResponseEntity.ok().headers(headers).body(pdf);
		}).orElseGet(() -> ResponseEntity.notFound().build());
	}
*/
	private BigDecimal nullSafe(BigDecimal v) {
		return v == null ? BigDecimal.ZERO : v;
	}

	private String nz(String s) {
		return s == null ? null : s;
	}

	private boolean isBlank(String s) {
		return s == null || s.isBlank();
	}

	// Helpers for form mapping
	private String first(MultiValueMap<String, String> form, String... keys) {
		if (form == null || keys == null)
			return null;
		for (String k : keys) {
			if (k == null)
				continue;
			String v = form.getFirst(k);
			if (v != null && !v.isBlank())
				return v.trim();
		}
		return null;
	}

	private Long tryLong(MultiValueMap<String, String> form, String... keys) {
		String v = first(form, keys);
		return tryLongRaw(v);
	}

	private Long tryLongRaw(String v) {
		try {
			if (v == null || v.isBlank())
				return null;
			return Long.parseLong(v.trim());
		} catch (Exception e) {
			return null;
		}
	}

	private Boolean tryBool(MultiValueMap<String, String> form, String... keys) {
		String v = first(form, keys);
		if (v == null)
			return null;
		String s = v.trim().toLowerCase();
		if (s.equals("true") || s.equals("1") || s.equals("yes") || s.equals("on"))
			return true;
		if (s.equals("false") || s.equals("0") || s.equals("no") || s.equals("off"))
			return false;
		return null;
	}

	private BigDecimal tryBig(MultiValueMap<String, String> form, String... keys) {
		String v = first(form, keys);
		return tryBigRaw(v);
	}

	private BigDecimal tryBigRaw(String v) {
		try {
			if (v == null || v.isBlank())
				return null;
			return new BigDecimal(v.trim());
		} catch (Exception e) {
			return null;
		}
	}

	public static class EstimatePayload {
		public String codeServiceSpecial;
		public Long agenceId;
		public Boolean tvaActive;
		public String remiseType; // PCT | FIXE | null
		public BigDecimal remiseValeur;
		public Long serviceId;
		public String typeColis; // EMS, LETTRE_SUIVIE, LETTRE_RECOMMANDEE, VALEUR_DECLAREE, COLIS,
									// MARCHANDISES_NON_SUIVIES
		@JsonAlias({ "items", "colis" })
		public List<Item> items;
	}

	public static class Item {
		@JsonAlias({ "poids", "poidsGr", "poidsGrammes", "poids_grammes" })
		public BigDecimal poids;
		@JsonAlias({ "description", "libelle" })
		public String description;
		@JsonAlias({ "accuseReception", "ar", "accuse_reception" })
		public Boolean accuseReception;
		@JsonAlias({ "zoneId", "zone_id", "zone" })
		public Long zoneId;
	}

	public static class CreatePayload extends EstimatePayload {
		public Long clientId;
		@JsonAlias({ "expedNom", "expediteurNom", "senderName", "exped_name", "sender_name", "shipperName",
				"nomExpediteur" })
		public String expedNom;
		@JsonAlias({ "expedAdresse", "expediteurAdresse", "senderAddress", "exped_address", "sender_address",
				"shipperAddress", "adresseExpediteur" })
		public String expedAdresse;
		@JsonAlias({ "expedVille", "expediteurVille", "expedSubdivision", "senderCity", "senderSubdivision",
				"exped_city", "sender_city", "shipperCity", "villeExpediteur" })
		public String expedVille;
		@JsonAlias({ "expedPays", "expediteurPays", "senderCountry", "exped_country", "sender_country",
				"shipperCountry", "paysExpediteur" })
		public String expedPays;
		@JsonAlias({ "expedTel", "expediteurTel", "senderPhone", "exped_phone", "sender_phone", "shipperPhone",
				"telExpediteur" })
		public String expedTel;
		@JsonAlias({ "expedEmail", "expediteurEmail", "senderEmail", "exped_email", "sender_email", "shipperEmail",
				"emailExpediteur" })
		public String expedEmail;
		@JsonAlias({ "deposantNom" })
		public String deposantNom;
		@JsonAlias({ "deposantCni" })
		public String deposantCni;
		@JsonAlias({ "destNom", "destinataireNom", "receiverName", "recipientName", "nomDest", "dest_name",
				"nomDestinataire", "contactName" })
		public String destNom;
		@JsonAlias({ "destAdresse", "destinataireAdresse", "receiverAddress", "recipientAddress", "adresseDest",
				"dest_address", "adresseDestinataire" })
		public String destAdresse;
		@JsonAlias({ "destVille", "destinataireVille", "destSubdivision", "receiverCity", "receiverSubdivision",
				"recipientCity", "villeDest", "dest_city", "villeDestinataire", "city" })
		public String destVille;
		@JsonAlias({ "destPays", "destinatairePays", "receiverCountry", "recipientCountry", "paysDest", "dest_country",
				"paysDestinataire", "country" })
		public String destPays;
		@JsonAlias({ "destTel", "destinataireTel", "receiverPhone", "recipientPhone", "telDest", "dest_phone",
				"telephoneDestinataire" })
		public String destTel;
		public String numeroEnvoi; // non utilisé pour la génération, conservé pour compat éventuelle
		public String typeEnvoi; // NATIONAL | INTERNATIONAL
		public String typeColis; // EMS, LETTRE_SUIVIE, LETTRE_RECOMMANDEE, VALEUR_DECLAREE, COLIS,
									// MARCHANDISES_NON_SUIVIES
		// Objets imbriqués éventuels du portail
		@JsonAlias({ "expediteur", "sender" })
		public Person expediteur;
		@JsonAlias({ "destinataire", "receiver", "recipient", "beneficiary" })
		public Person destinataire;
	}

	public static class Person {
		public String nom;
		public String adresse;
		public String ville;
		public String pays;
		public String tel;
		public String email;
		public String cni;
	}

	public static class PayerPayload {
		public String mode; // ESPECES, CHEQUE, VIREMENT, MOBILE
		public BigDecimal montant;
		public String reference;
	}

	public static class EnvoiListRow {
		public Long id;
		public String numeroEnvoi;
		public java.time.Instant dateDepot;
		public String statut;
		public BigDecimal totalHt;
		public BigDecimal totalTva;
		public BigDecimal totalTtc;
		public String expedNom;
		public String destNom;
		public String agenceNom;
		public String clientNom;
		public BigDecimal poidsTotal;
		public String destination;
		public String destVille;
		public String destPays;
	}

	private static String mapTypeColisToServiceIndicator(String typeColis) {
		if (typeColis == null || typeColis.isBlank()) {
			return "CP";
		}
		String v = typeColis.trim().toUpperCase();
		switch (v) {
		case "EMS":
			return "EE";
		case "LETTRE_SUIVIE":
		case "LETTRE SUIVIE":
		case "SUIVIE":
			return "LX";
		case "LETTRE_RECOMMANDEE":
		case "LETTRE RECOMMANDEE":
		case "RECOMMANDEE":
			return "RR";
		case "VALEUR_DECLAREE":
		case "VALEUR DECLAREE":
			return "VA";
		case "COLIS":
			return "CP";
		case "MARCHANDISES_NON_SUIVIES":
		case "MARCHANDISES NON SUIVIES":
		case "MARCHANDISES":
			return "UA";
		default:
			return "CP";
		}
	}

	private static String trimTo(String s, int max) {
		if (s == null)
			return null;
		String v = s.trim();
		if (max <= 0)
			return "";
		return v.length() <= max ? v : v.substring(0, max);
	}
}
