package com.campost.dmp.client.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.client.entity.Client;
import com.campost.dmp.client.entity.ClientDTO;
import com.campost.dmp.client.entity.ClientMapper;
import com.campost.dmp.client.repository.ClientRepository;
import com.campost.dmp.facturation.repository.ColisRepository;
import com.campost.dmp.facturation.repository.EnvoiRepository;
import com.campost.dmp.facturation.service.ParametreSystemeService;
import com.campost.dmp.facturation.service.PdfReceiptService;
import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.referentiel.entity.TypeClient;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.ArrondissementRepository;
import com.campost.dmp.referentiel.repository.GroupeRepository;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.TypeClientRepository;
import com.campost.dmp.referentiel.repository.UtilisateurRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;
import com.campost.dmp.security.service.AuditLogService;

import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.net.URI;
import java.security.SecureRandom;
import java.util.*;

@RestController
@RequestMapping("/api/clients")
@RequiredArgsConstructor
public class ClientController {

	private final ClientRepository repo;
	private final TypeClientRepository typeRepo;
	private final ArrondissementRepository villeRepo;
	private final PaysRepository paysRepo;
	private final AuditLogService audit;
	private final UtilisateurRepository userRepo;
	private final GroupeRepository groupeRepo;
	private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

	/*
	 * public ClientController(ClientRepository repo, TypeClientRepository typeRepo,
	 * AuditLogService audit, UtilisateurRepository userRepo, GroupeRepository
	 * groupeRepo) { this.repo = repo; this.typeRepo = typeRepo; this.audit = audit;
	 * this.userRepo = userRepo; this.groupeRepo = groupeRepo; }
	 */

	private Optional<Groupe> findAnyClientGroup() {
		try {
			for (Groupe g : groupeRepo.findAll()) {

				String code = g.getCode();
				if (code != null && code.toUpperCase().contains("CLIENT")) {
					return Optional.of(g);
				}
			}
		} catch (Exception ignored) {
		}
		return Optional.empty();
	}

	private String generateCode() {
		long n = repo.count() + 1;
		String candidate;
		do {
			candidate = String.format("CLT%05d", n++);
		} while (repo.existsByCode(candidate));
		return candidate;
	}

	public static class ClientPayload {
		public Long id;
		public String code;
		public String raisonSociale;
		public Long typeClientId;
		public String adresse;
		public Long villeId;
		public Long paysId;
		public String email;
		public String tel;
		public String nif;
		public String compteBancaire;
		public Boolean appliqueTva;
		public java.math.BigDecimal remisePct;
		// identifiants portail optionnels pour clients sous contrat
		public String portalLogin;
		public String portalPassword;
		public String typeClient;
		public Boolean status;

	}

	@GetMapping
	public ResponseEntity<?> list(@RequestParam(required = false) String q) {
		try {
			// Préparer la recherche en minuscules si q est fourni
			String qq = (q != null && !q.isBlank()) ? q.toLowerCase() : null;

			// Récupérer la liste filtrée ou complète
			List<Client> all = (qq != null) ? repo.search(qq) : repo.findAll();
			System.out.println(all.size());

			// Transformer en DTO
			List<ClientDTO> dtos = all.stream()
					.map(c -> ClientDTO.builder().id(c.getId()).code(c.getCode()).raisonSociale(c.getRaisonSociale())
							.adresse(c.getAdresse()).email(c.getEmail()).tel(c.getTel()).nif(c.getNif())
							.compteBancaire(c.getCompteBancaire()).status(c.isStatus())
							 .remisePct(c.getRemisePct() != null ? c.getRemisePct() : BigDecimal.ZERO)
							// TypeClient
							.typeClientId(c.getTypeClient() != null ? c.getTypeClient().getId() : null)
							.typeClientLibelle(c.getTypeClient() != null ? c.getTypeClient().getLibelle() : null)
							// Ville
							.villeId(c.getVille() != null ? c.getVille().getId() : null)
							.villeNom(c.getVille() != null ? c.getVille().getName() : null)
							// Pays
							.paysId(c.getPays() != null ? c.getPays().getId() : null)
							.paysNom(c.getPays() != null ? c.getPays().getNom() : null).build())
					.collect(Collectors.toList());
			System.out.println(dtos.size());
			return ResponseEntity.ok(dtos);

		} catch (Exception e) {
			return ResponseEntity.status(500).body(Map.of("error", "LIST_FAILED", "type", e.getClass().getName(),
					"message", String.valueOf(e.getMessage())));
		}
	}

	@GetMapping("/{id}")
	public ResponseEntity<ClientDTO> get(@PathVariable Long id) {
		Optional<Client> optClient = repo.findById(id);

		if (optClient.isEmpty()) {
			return ResponseEntity.status(404).build();
		}

		Client c = optClient.get();

		ClientDTO dto = ClientDTO.builder().id(c.getId()).code(c.getCode()).raisonSociale(c.getRaisonSociale())
				.adresse(c.getAdresse()).email(c.getEmail()).tel(c.getTel()).nif(c.getNif())
				.compteBancaire(c.getCompteBancaire()).status(c.isStatus())
				 .remisePct(c.getRemisePct() != null ? c.getRemisePct() : BigDecimal.ZERO)
				// TypeClient
				.typeClientId(c.getTypeClient() != null ? c.getTypeClient().getId() : null)
				.typeClientLibelle(c.getTypeClient() != null ? c.getTypeClient().getLibelle() : null)
				// Ville
				.villeId(c.getVille() != null ? c.getVille().getId() : null)
				.villeNom(c.getVille() != null ? c.getVille().getName() : null)
				// Pays
				.paysId(c.getPays() != null ? c.getPays().getId() : null)
				.paysNom(c.getPays() != null ? c.getPays().getNom() : null).build();

		return ResponseEntity.ok(dto);
	}

	@GetMapping("/by-code/{code}")
	public ResponseEntity<ClientDTO> getByCode(@PathVariable String code) {
		Optional<Client> optClient = repo.findByCode(code);

		if (optClient.isEmpty()) {
			return ResponseEntity.status(404).build();
		}

		Client c = optClient.get();

		ClientDTO dto = ClientDTO.builder().id(c.getId()).code(c.getCode()).raisonSociale(c.getRaisonSociale())
				.adresse(c.getAdresse()).email(c.getEmail()).tel(c.getTel()).nif(c.getNif())
				.compteBancaire(c.getCompteBancaire()).status(c.isStatus())
				 .remisePct(c.getRemisePct() != null ? c.getRemisePct() : BigDecimal.ZERO)
				// TypeClient
				.typeClientId(c.getTypeClient() != null ? c.getTypeClient().getId() : null)
				.typeClientLibelle(c.getTypeClient() != null ? c.getTypeClient().getLibelle() : null)
				// Ville
				.villeId(c.getVille() != null ? c.getVille().getId() : null)
				.villeNom(c.getVille() != null ? c.getVille().getName() : null)
				// Pays
				.paysId(c.getPays() != null ? c.getPays().getId() : null)
				.paysNom(c.getPays() != null ? c.getPays().getNom() : null).build();

		return ResponseEntity.ok(dto);
	}

	@PostMapping
	public ResponseEntity<?> create(@RequestBody ClientPayload payload) {

		/*
		 * ======================= VALIDATIONS DE BASE =======================
		 */
		if (payload.id != null)
			return ResponseEntity.badRequest().body("ID must be null on create");

		if (payload.raisonSociale == null || payload.raisonSociale.isBlank())
			return ResponseEntity.badRequest().body("RAISON_REQUIRED");

		if (payload.adresse == null || payload.adresse.isBlank())
			return ResponseEntity.badRequest().body("ADRESSE_REQUIRED");

		if (payload.nif == null || payload.nif.isBlank())
			return ResponseEntity.badRequest().body("NIF_REQUIRED");

		if (payload.typeClientId == null)
			return ResponseEntity.badRequest().body("TYPE_CLIENT_REQUIRED");

		/*
		 * ======================= TYPE CLIENT =======================
		 */
		Optional<TypeClient> opt = typeRepo.findById(payload.typeClientId);
		if (opt.isEmpty()) {
			return ResponseEntity.badRequest().body(Map.of("error", "TYPE_CLIENT_NOT_FOUND"));
		}
		TypeClient typeClient = opt.get();

		boolean isContrat = "CONTRAT".equalsIgnoreCase(typeClient.getLibelle());

		/*
		 * ======================= LOGIN / PASSWORD (AVANT TOUT) =======================
		 */
		String login = null;
		String tempPassword = null;
 
		if (isContrat) {
			login = (payload.portalLogin != null && !payload.portalLogin.isBlank())
					? payload.portalLogin.trim().toLowerCase()
					: (payload.email != null ? payload.email.trim().toLowerCase() : null);

			if (login == null || login.isBlank())
				return ResponseEntity.badRequest().body("LOGIN_REQUIRED_FOR_CONTRAT");

			if (userRepo.findByLogin(login).isPresent())
				return ResponseEntity.status(422).body("LOGIN_ALREADY_EXISTS");

			tempPassword = (payload.portalPassword != null && !payload.portalPassword.isBlank())
					? payload.portalPassword
					: generateTempPassword();

		} else {
			if (payload.email != null && !payload.email.isBlank()) {
				login = payload.email.trim().toLowerCase();

				if (userRepo.findByLogin(login).isPresent())
					return ResponseEntity.status(422).body("LOGIN_ALREADY_EXISTS");

				tempPassword = generateTempPassword();
			}
		}

		/*
		 * ======================= CODE CLIENT =======================
		 */
		String code = (payload.code != null && !payload.code.isBlank()) ? payload.code.trim() : generateCode();

		if (repo.existsByCode(code))
			return ResponseEntity.status(422).body("CODE_EXISTS");

		/*
		 * ======================= CREATION CLIENT =======================
		 */
		Client client = new Client();
		client.setCode(code);
		client.setRaisonSociale(payload.raisonSociale);
		client.setTypeClient(typeClient);
		client.setAdresse(payload.adresse);
		client.setEmail(payload.email);
		client.setTel(payload.tel);
		client.setNif(payload.nif);
		client.setCompteBancaire(payload.compteBancaire);
		client.setRemisePct(payload.remisePct != null ? payload.remisePct : BigDecimal.ZERO);
		client.setStatus(true);

		if (payload.villeId != null)
			villeRepo.findById(payload.villeId).ifPresent(client::setVille);

		if (payload.paysId != null)
			paysRepo.findById(payload.paysId).ifPresent(client::setPays);

		try {
			Client saved = repo.save(client);
			audit.log("CLIENT_CREATE", "Client", String.valueOf(saved.getId()), true, "INFO", null);

			Map<String, Object> response = new HashMap<>();
			response.put("client", saved);

			/*
			 * ======================= CREATION UTILISATEUR =======================
			 */
			if (login != null && tempPassword != null) {
				Utilisateur u = new Utilisateur();
				u.setLogin(login);
				u.setPasswordHash(encoder.encode(tempPassword));
				u.setLoginup(isContrat);
				u.setActive(Boolean.TRUE);
				u.setClientId(saved.getId());
				u.setMustChangePassword(Boolean.TRUE);
				if (u.getGroupes() == null)
					u.setGroupes(new HashSet<>());
				findAnyClientGroup().ifPresent(g -> u.getGroupes().add(g));

				userRepo.save(u);

				response.put("credentials", Map.of("login", login, "temporaryPassword", tempPassword));
			}

			return ResponseEntity.created(URI.create("/api/clients/" + saved.getId())).body(response);

		} catch (Exception e) {
			audit.log("CLIENT_CREATE", "Client", null, false, "ERROR", e.getMessage());
			return ResponseEntity.status(500).body(Map.of("error", "CREATE_FAILED", "message", e.getMessage()));
		}
	}

	private static final String ALPHANUM = "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnpqrstuvwxyz23456789";

	private String generateTempPassword() {
		SecureRandom rnd = new SecureRandom();
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 8; i++)
			sb.append(ALPHANUM.charAt(rnd.nextInt(ALPHANUM.length())));
		return sb.toString();
	}

	
	
	
	
	/*
	 * @PutMapping("/{id}") public ResponseEntity<?> update(@PathVariable Long
	 * id, @RequestBody ClientPayload payload) { return
	 * repo.findById(id).map(existing -> {
	 * existing.setTypeClient(payload.typeClient); if (payload.code != null)
	 * existing.setCode(payload.code); if (payload.raisonSociale != null)
	 * existing.setRaisonSociale(payload.raisonSociale); if (payload.typeClientId !=
	 * null) { Optional<TypeClient> t = typeRepo.findById(payload.typeClientId); if
	 * (t.isEmpty()) return
	 * ResponseEntity.badRequest().body("TYPE_CLIENT_NOT_FOUND");
	 * existing.setTypeClientId(t.get().getId()); String lib = t.get().getLibelle();
	 * //EnumTypeClient et = (lib != null && lib.toUpperCase().contains("CONTRAT"))
	 * ? EnumTypeClient.CONTRAT : EnumTypeClient.OCCASIONNEL; //
	 * existing.setTypeClient(et); } if (payload.adresse != null)
	 * existing.setAdresse(payload.adresse); existing.setVille(payload.ville);
	 * existing.setPays(payload.pays); existing.setEmail(payload.email);
	 * existing.setTel(payload.tel); if (payload.nif != null)
	 * existing.setNif(payload.nif);
	 * existing.setCompteBancaire(payload.compteBancaire); if (payload.appliqueTva
	 * != null) existing.setAppliqueTva(payload.appliqueTva); if (payload.remisePct
	 * != null) existing.setRemisePct(payload.remisePct); if (existing.getAdresse()
	 * == null || existing.getAdresse().isBlank()) return
	 * ResponseEntity.badRequest().body("ADRESSE_REQUIRED"); if (existing.getNif()
	 * == null || existing.getNif().isBlank()) return
	 * ResponseEntity.badRequest().body("NIF_REQUIRED"); try { Client saved =
	 * repo.save(existing); audit.log("CLIENT_UPDATE","Client",
	 * String.valueOf(saved.getId()), true, "INFO", null);
	 * 
	 * Map<String,Object> response = new HashMap<>(); response.put("client", saved);
	 * 
	 * // Synchroniser le compte portail si client CONTRAT if
	 * ("CONTRAT".equals(saved.getTypeClient())) {// a refaire pas bon //if
	 * (EnumTypeClient.CONTRAT.equals(saved.getTypeClient())) {
	 * Optional<Utilisateur> uOpt = userRepo.findByClientId(saved.getId()); if
	 * (uOpt.isPresent()) { Utilisateur u = uOpt.get(); boolean changed = false; //
	 * Mettre à jour le login si demandé explicitement if (payload.portalLogin !=
	 * null && !payload.portalLogin.isBlank()) { String newLogin =
	 * payload.portalLogin.trim().toLowerCase(); if
	 * (!newLogin.equalsIgnoreCase(u.getLogin())) { if
	 * (userRepo.existsByLogin(newLogin)) { return
	 * ResponseEntity.status(409).body(Map.of("error","LOGIN_EXISTS")); }
	 * u.setLogin(newLogin); changed = true; } } else if (payload.email != null &&
	 * payload.email.trim().length() > 0) { // Si pas de portalLogin fourni mais
	 * email présent, aligner le login sur l'email String newLogin =
	 * payload.email.trim().toLowerCase(); if
	 * (!newLogin.equalsIgnoreCase(u.getLogin())) { if
	 * (userRepo.existsByLogin(newLogin)) { // si l'email est déjà pris en tant que
	 * login, ignorer silencieusement pour éviter conflit } else {
	 * u.setLogin(newLogin); changed = true; } } } // Mettre à jour le mot de passe
	 * si fourni if (payload.portalPassword != null &&
	 * !payload.portalPassword.isBlank()) {
	 * u.setPasswordHash(encoder.encode(payload.portalPassword));
	 * u.setMustChangePassword(Boolean.TRUE); changed = true;
	 * response.put("credentials", Map.of("login", u.getLogin(),
	 * "temporaryPassword", payload.portalPassword)); } if (changed) {
	 * userRepo.save(u); } // S'assurer de l'appartenance au groupe CLIENT try {
	 * boolean hasClientGroup = (u.getGroupes() != null) &&
	 * u.getGroupes().stream().anyMatch(g -> { String code = g.getCode(); return
	 * code != null && code.toUpperCase().contains("CLIENT"); }); if
	 * (!hasClientGroup) { if (u.getGroupes() == null) u.setGroupes(new
	 * java.util.HashSet<>()); findAnyClientGroup().ifPresent(g ->
	 * u.getGroupes().add(g)); userRepo.save(u); } } catch (Exception ignored) {} }
	 * else { // Aucun compte portail existant: en créer un si des infos portail
	 * sont fournies String desired = (payload.portalLogin != null &&
	 * !payload.portalLogin.isBlank()) ? payload.portalLogin.trim().toLowerCase() :
	 * null; if (desired != null && userRepo.findByLogin(desired).isPresent()) {
	 * return
	 * ResponseEntity.status(409).body(java.util.Map.of("error","LOGIN_EXISTS")); }
	 * if (desired != null || (saved.getEmail() != null &&
	 * !saved.getEmail().isBlank())) { String baseLogin = desired != null ? desired
	 * : saved.getEmail().trim().toLowerCase(); String login = baseLogin; int suffix
	 * = 1; while (userRepo.findByLogin(login).isPresent()) { login = baseLogin +
	 * suffix++; } String tempPassword = (payload.portalPassword != null &&
	 * !payload.portalPassword.isBlank()) ? payload.portalPassword :
	 * generateTempPassword();
	 * 
	 * Utilisateur u = new Utilisateur(); u.setLogin(login);
	 * u.setPasswordHash(encoder.encode(tempPassword)); u.setActive(Boolean.TRUE);
	 * u.setClientId(saved.getId()); u.setMustChangePassword(Boolean.TRUE); if
	 * (u.getGroupes() == null) u.setGroupes(new java.util.HashSet<>());
	 * findAnyClientGroup().ifPresent(g -> u.getGroupes().add(g)); userRepo.save(u);
	 * audit.log("PORTAIL_ACCOUNT_CREATE","Utilisateur", null, true, "INFO",
	 * "from client update id="+saved.getId()); response.put("credentials",
	 * Map.of("login", login, "temporaryPassword", tempPassword)); } } }
	 * 
	 * return ResponseEntity.ok(response); } catch (Exception e) {
	 * audit.log("CLIENT_UPDATE","Client", String.valueOf(id), false, "ERROR",
	 * String.valueOf(e.getMessage())); return
	 * ResponseEntity.status(500).body(java.util.Map.of( "error", "UPDATE_FAILED",
	 * "type", e.getClass().getName(), "message", String.valueOf(e.getMessage()) ));
	 * } }).orElseGet(() -> ResponseEntity.status(404).build()); }
	 */
	
	@PutMapping("/{id}")
	public ResponseEntity<ClientDTO> update(
	        @PathVariable Long id,
	        @RequestBody ClientPayload payload
	) {

	    Optional<Client> optClient = repo.findById(id);
	    if (optClient.isEmpty()) {
	        return ResponseEntity.notFound().build();
	    }

	    Client client = optClient.get();

	    // ======================= TYPE CLIENT =======================
	    if (payload.typeClientId != null) {
	        Optional<TypeClient> tOpt = typeRepo.findById(payload.typeClientId);
	        if (tOpt.isEmpty()) {
	            return ResponseEntity.badRequest().build();
	        }
	        client.setTypeClient(tOpt.get());
	    }

	    boolean isContrat = client.getTypeClient() != null
	            && "CONTRAT".equalsIgnoreCase(client.getTypeClient().getLibelle());

	    // ======================= MISE À JOUR CLIENT =======================
	    if (payload.code != null && !payload.code.isBlank())
	        client.setCode(payload.code.trim());

	    if (payload.raisonSociale != null)
	        client.setRaisonSociale(payload.raisonSociale);

	    if (payload.adresse != null)
	        client.setAdresse(payload.adresse);

	    if (payload.email != null)
	        client.setEmail(payload.email);

	    if (payload.tel != null)
	        client.setTel(payload.tel);

	    if (payload.nif != null)
	        client.setNif(payload.nif);

	    if (payload.compteBancaire != null)
	        client.setCompteBancaire(payload.compteBancaire);

	    if (payload.remisePct != null)
	        client.setRemisePct(payload.remisePct);

	    if (payload.villeId != null) {
	        villeRepo.findById(payload.villeId).ifPresent(client::setVille);
	    }

	    if (payload.paysId != null) {
	        paysRepo.findById(payload.paysId).ifPresent(client::setPays);
	    }

	    // ======================= LOGIN =======================
	    String desiredLogin = null;

	    if (isContrat) {
	        desiredLogin = (payload.portalLogin != null && !payload.portalLogin.isBlank())
	                ? payload.portalLogin.trim().toLowerCase()
	                : (payload.email != null ? payload.email.trim().toLowerCase() : null);

	        if (desiredLogin == null || desiredLogin.isBlank()) {
	            return ResponseEntity.badRequest().build();
	        }
	    } else if (payload.email != null && !payload.email.isBlank()) {
	        desiredLogin = payload.email.trim().toLowerCase();
	    }

	    // ======================= UTILISATEUR =======================
	    Optional<Utilisateur> uOpt = userRepo.findByClientId(client.getId());
	    boolean userChanged = false;
	    Utilisateur user = null;

	    if (uOpt.isPresent()) {
	        user = uOpt.get();

	        if (desiredLogin != null && !desiredLogin.equalsIgnoreCase(user.getLogin())) {
	        	boolean exist=userRepo.existsByLogin(desiredLogin);
	            if (exist==false) {
	            	user.setLogin(desiredLogin);
	 	            userChanged = true;
	            }
	           
	        }

	    } else if (desiredLogin != null) {
	    	boolean exist=userRepo.existsByLogin(desiredLogin);
	    	 if (exist==false) {
	    		 user = new Utilisateur();
	 	        user.setLogin(desiredLogin);
	 	        user.setPasswordHash(
	 	                encoder.encode(
	 	                        payload.portalPassword != null && !payload.portalPassword.isBlank()
	 	                                ? payload.portalPassword
	 	                                : generateTempPassword()
	 	                )
	 	        );
	 	        user.setActive(Boolean.TRUE);
	 	        user.setClientId(client.getId());
	 	        user.setMustChangePassword(Boolean.TRUE);
	 	        user.setGroupes(new HashSet<>());

	 	        // Solution : variable finale pour lambda
	 	        Utilisateur finalUser = user;
	 	        findAnyClientGroup().ifPresent(g -> finalUser.getGroupes().add(g));

	 	        userChanged = true;
	        }

	        
	    }

	   /* if (user != null
	            && payload.portalPassword != null
	            && !payload.portalPassword.isBlank()) {

	        user.setPasswordHash(encoder.encode(payload.portalPassword));
	        user.setMustChangePassword(Boolean.TRUE);
	        userChanged = true;
	    }*/

	    // ======================= SAUVEGARDE =======================
	    try {
	        Client saved = repo.save(client);

	        if (userChanged && user != null) {
	            userRepo.save(user);
	        }

	        audit.log(
	                "CLIENT_UPDATE",
	                "Client",
	                String.valueOf(saved.getId()),
	                true,
	                "INFO",
	                null
	        );

	        // Conversion vers DTO
	        ClientDTO dto = ClientMapper.toDto(saved);
	        return ResponseEntity.ok(dto);

	    } catch (Exception e) {

	        audit.log(
	                "CLIENT_UPDATE",
	                "Client",
	                String.valueOf(id),
	                false,
	                "ERROR",
	                e.getMessage()
	        );

	        return ResponseEntity.status(500).build();
	    }
	}



	
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@PathVariable Long id) {
		if (repo.existsById(id)) {
			repo.deleteById(id);
			audit.log("CLIENT_DELETE", "Client", String.valueOf(id), true, "WARN", null);
			return ResponseEntity.noContent().build();
		}
		return ResponseEntity.<Void>notFound().build();
	}

	@PatchMapping("status/{id}")
	public ResponseEntity<Void> toggleStatus(@PathVariable Long id, @RequestParam(required = false) Boolean active) {
		
		Optional<Client> optClient = repo.findById(id);

		if (optClient.isEmpty()) {
			return ResponseEntity.notFound().build();
		}

		Client client = optClient.get();

		// Si active est fourni, on l'utilise, sinon on inverse le status actuel
		if (active != null) {
			client.setStatus(active);
		} else {
			client.setStatus(!client.isStatus());
		}

		repo.save(client);

		audit.log("CLIENT_STATUS_CHANGE", "Client", String.valueOf(id), true, "INFO",
				"Status changed to " + client.isStatus());

		return ResponseEntity.noContent().build();
	}

	@PostMapping("/{id}/reset-portal-password")
	public ResponseEntity<?> resetPortalPassword(@PathVariable Long id) {
		return repo.findById(id).map(client -> {
			// if (!EnumTypeClient.CONTRAT.equals(client.getTypeClient())) {
			if (!"CONTRAT".equals(client.getTypeClient())) {
				return ResponseEntity.status(400).body(java.util.Map.of("error", "CLIENT_NOT_CONTRACT"));
			}
			String temp = generateTempPassword();
			// Trouver le compte portail
			Optional<Utilisateur> uOpt = userRepo.findByClientId(client.getId());
			if (uOpt.isPresent()) {
				Utilisateur u = uOpt.get();
				u.setPasswordHash(encoder.encode(temp));
				u.setMustChangePassword(Boolean.TRUE);
				userRepo.save(u);
				audit.log("PORTAIL_PASSWORD_RESET", "Utilisateur", String.valueOf(u.getId()), true, "INFO", null);
				return ResponseEntity.ok(java.util.Map.of("login", u.getLogin(), "temporaryPassword", temp));
			} else {
				// Créer un compte s'il n'existe pas encore
				String baseLogin = (client.getEmail() != null && !client.getEmail().isBlank())
						? client.getEmail().trim().toLowerCase()
						: client.getCode().toLowerCase();
				String login = baseLogin;
				int suffix = 1;
				while (userRepo.findByLogin(login).isPresent()) {
					login = baseLogin + suffix++;
				}
				Utilisateur u = new Utilisateur();
				u.setLogin(login);
				u.setPasswordHash(encoder.encode(temp));
				u.setActive(Boolean.TRUE);
				u.setClientId(client.getId());
				u.setMustChangePassword(Boolean.TRUE); 
				if (u.getGroupes() == null)
					u.setGroupes(new java.util.HashSet<>());
				findAnyClientGroup().ifPresent(g -> u.getGroupes().add(g));
				Utilisateur created = userRepo.save(u);
				audit.log("PORTAIL_ACCOUNT_CREATE", "Utilisateur", String.valueOf(created.getId()), true, "INFO",
						"from reset-portal-password client id=" + client.getId());
				return ResponseEntity.ok(java.util.Map.of("login", login, "temporaryPassword", temp));
			}
		}).orElseGet(() -> ResponseEntity.status(404).build());
	}
}
