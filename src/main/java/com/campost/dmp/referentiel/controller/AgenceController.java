package com.campost.dmp.referentiel.controller;



import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.facturation.repository.AvoirRepository;
import com.campost.dmp.referentiel.entity.Agence;
import com.campost.dmp.referentiel.entity.AgenceCreateRequest;
import com.campost.dmp.referentiel.entity.Arrondissement;
import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.entity.Region;
import com.campost.dmp.referentiel.entity.Zone;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.ArrondissementRepository;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.RegionRepository;
import com.campost.dmp.referentiel.repository.UtilisateurRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;
import com.campost.dmp.security.entity.UserScopeContext;

import java.net.URI;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/agences")
@RequiredArgsConstructor
public class AgenceController {

    private final AgenceRepository repo;
    private final ZoneRepository zoneRepo;
    private final PaysRepository paysRepository;
    private final RegionRepository regionRepository;
    private final ArrondissementRepository arrondissementRepository;
    private final UtilisateurRepository utilisateurrepository;
    
    /*public AgenceController(AgenceRepository repo, ZoneRepository zoneRepo) {
        this.repo = repo;
        this.zoneRepo = zoneRepo;
    }*/

  /*  static class ZoneMini { public Long id; public String code; public String libelle; }
    static class AgenceView {
        public Long id;
        public String code;
        public String designation;
        public String adresse;
        public String ville;
        public String pays;
        public String region;
        public String telephoneFixe;
        public String fax;
        public String boitePostale;
        public Boolean active;
       
    }*/
   /* private AgenceView toView(Agence a) {
        AgenceView v = new AgenceView();
        v.id = a.getId(); v.code = a.getCode(); v.designation = a.getDesignation();
        v.adresse = a.getAdresse(); v.ville = a.getVille(); v.pays = a.getPays(); v.region = a.getRegion();
        v.telephoneFixe = a.getTelephoneFixe(); v.fax = a.getFax(); v.boitePostale = a.getBoitePostale();
        v.active = a.getActive();
        
        return v;
    }*/
  /*  private AgenceView toView(Agence a) {
        if (a == null) {
            return null;
        }

        AgenceView v = new AgenceView();

        v.id = a.getId();
        v.code = a.getCode();
        v.designation = a.getDesignation();
        v.adresse = a.getAdresse();
        v.ville = a.getVille();

        // Pays
        v.pays = a.getPays().getNom();

        // Région (évite de renvoyer toute l'entité si inutile)
        v.region = a.getRegion().getName();

        v.telephoneFixe = a.getTelephoneFixe();
        v.fax = a.getFax();
        v.boitePostale = a.getBoitePostale();
        v.active = a.getActive();

        return v;
    }*/

/*
    @GetMapping
    public List<AgenceView> list(@RequestParam(name = "q", required = false) String q,
                                 @RequestParam(name = "active", required = false) Boolean active) {
        if (q != null && !q.isBlank()) {
            return repo.search(q, active).stream().map(this::toView).collect(java.util.stream.Collectors.toList());
        }
        if (active != null) {
            return repo.findByActive(active).stream().map(this::toView).collect(java.util.stream.Collectors.toList());
        }
        return repo.findAll().stream().map(this::toView).collect(java.util.stream.Collectors.toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<AgenceView> get(@PathVariable Long id) {
        return repo.findById(id)
                .map(a -> ResponseEntity.ok(toView(a)))
                .orElseGet(() -> ResponseEntity.status(404).body(null));
    }

    @GetMapping("/by-code/{code}")
    public ResponseEntity<AgenceView> getByCode(@PathVariable @NotBlank String code) {
        return repo.findByCode(code)
                .map(a -> ResponseEntity.ok(toView(a)))
                .orElseGet(() -> ResponseEntity.status(404).body(null));
    }
*/
    
    @GetMapping("/by-code/{code}")
    public ResponseEntity<Agence> getByCode(@PathVariable @NotBlank String code) {
        return repo.findByCode(code)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Agence> get(@PathVariable Long id) {
        return repo.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    
    @PostMapping
    public ResponseEntity<Agence> create(
            @Valid @RequestBody AgenceCreateRequest payload
    ) {
        /* =======================
           Validations métier
           ======================= */
        if (payload.getCode() == null || payload.getCode().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        if (repo.existsByCode(payload.getCode())) {
            return ResponseEntity.unprocessableEntity().build();
        }

        if (payload.getPays() == null || payload.getPays().getId() == null ||
            payload.getRegion() == null || payload.getRegion().getId() == null ||
            payload.getVille() == null || payload.getVille().getId() == null) {
            return ResponseEntity.badRequest().build();
        }

        /* =======================
           Chargement des relations
           ======================= */
        Pays pays = paysRepository.findById(payload.getPays().getId())
                .orElseThrow(() -> new IllegalArgumentException("Pays invalide"));

        Region region = regionRepository.findById(payload.getRegion().getId())
                .orElseThrow(() -> new IllegalArgumentException("Région invalide"));

        Arrondissement arrondissement = arrondissementRepository
                .findById(payload.getVille().getId())
                .orElseThrow(() -> new IllegalArgumentException("Arrondissement invalide"));

        /* =======================
           Construction de l'entité
           ======================= */
        Agence agence = Agence.builder()
                .code(payload.getCode())
                .designation(payload.getDesignation())
                .telephoneFixe(payload.getTelephoneFixe())
                .fax(payload.getFax())
                .boitePostale(payload.getBoitePostale())
                .adresse(payload.getAdresse())
                .pays(pays)
                .region(region)
                .arrondissement(arrondissement)
                .active(payload.getActive() != null ? payload.getActive() : Boolean.TRUE)
                .build();

        /* =======================
           Persistance
           ======================= */
        Agence saved = repo.save(agence);

        /* =======================
           Retour ENTITÉ
           ======================= */ 
        return ResponseEntity
                .created(URI.create("/api/agences/" + saved.getId()))
                .body(saved);
    }
    
    
    @PutMapping("/{id}")
    public ResponseEntity<Agence> update(
            @PathVariable Long id,
            @Valid @RequestBody AgenceCreateRequest payload
    ) {
        /* =======================
           Vérification existence
           ======================= */
        Agence existing = repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Agence introuvable"
                ));

        /* =======================
           Validations métier
           ======================= */
        if (payload.getCode() == null || payload.getCode().isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        // Vérifier unicité du code (si modifié)
        if (!existing.getCode().equals(payload.getCode())
                && repo.existsByCode(payload.getCode())) {
            return ResponseEntity.unprocessableEntity().build();
        }

        if (payload.getPays() == null || payload.getPays().getId() == null ||
            payload.getRegion() == null || payload.getRegion().getId() == null ||
            payload.getVille() == null || payload.getVille().getId() == null) {
            return ResponseEntity.badRequest().build();
        }

        /* =======================
           Chargement des relations
           ======================= */
        Pays pays = paysRepository.findById(payload.getPays().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Pays invalide"
                ));

        Region region = regionRepository.findById(payload.getRegion().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Région invalide"
                ));

        Arrondissement arrondissement = arrondissementRepository
                .findById(payload.getVille().getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Arrondissement invalide"
                ));

        /* =======================
           Mise à jour de l'entité
           ======================= */
        existing.setCode(payload.getCode());
        existing.setDesignation(payload.getDesignation());
        existing.setTelephoneFixe(payload.getTelephoneFixe());
        existing.setFax(payload.getFax());
        existing.setBoitePostale(payload.getBoitePostale());
        existing.setAdresse(payload.getAdresse());
        existing.setPays(pays);
        existing.setRegion(region);
        existing.setArrondissement(arrondissement);
        existing.setActive(
                payload.getActive() != null ? payload.getActive() : existing.getActive()
        );

        /* =======================
           Persistance
           ======================= */
        Agence saved = repo.save(existing);

        return ResponseEntity.ok(saved);
    }

 
    @GetMapping
    public ResponseEntity<List<Agence>> list(
            @RequestParam(name = "q", required = false) String q,
            @RequestParam(name = "active", required = false) Boolean active
    ) {
        List<Agence> result;

        if (q != null && !q.isBlank()) {
            result = repo.search(q, active);
        } else if (active != null) {
            result = repo.findByActive(active);
        } else {
            result = repo.findAll();
        }

        return ResponseEntity.ok(result);
    }

    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
    @PatchMapping("/{id}/desactiver")
    public ResponseEntity<Agence> desactiver(@PathVariable Long id) {
        return repo.findById(id)
                .map(agence -> {
                    agence.setActive(Boolean.FALSE);
                    return ResponseEntity.ok(repo.save(agence));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/{id}/activer")
    public ResponseEntity<Agence> activer(@PathVariable Long id) {
        return repo.findById(id)
                .map(agence -> {
                    agence.setActive(Boolean.TRUE);
                    return ResponseEntity.ok(repo.save(agence));
                })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/desactiver")
    public ResponseEntity<Agence> desactiverPost(@PathVariable Long id) {
        return desactiver(id);
    }

    @PostMapping("/{id}/activer")
    public ResponseEntity<Agence> activerPost(@PathVariable Long id) {
        return activer(id);
    }
    
    
    private boolean isAuthenticated(Authentication authentication) {
		return authentication != null && authentication.isAuthenticated();
	}
    
    public static Utilisateur currentUser(Authentication authentication) {
        if (!(authentication.getPrincipal() instanceof Utilisateur user)) {
            throw new AccessDeniedException("Utilisateur non authentifié");
        }
        return user;
    }
    @GetMapping("/me/agence")
    @Transactional(readOnly = true)
    public ResponseEntity<AgenceView> getMyAgence(Authentication authentication) {

        Utilisateur user = currentUser(authentication);

        if (user.getAgence() == null) {
            return ResponseEntity.notFound().build();
        }

        Agence agence = repo
                .findByIdWithArrondissement(user.getAgence().getId())
                .orElseThrow();

        AgenceView view = mapToView(agence);

        return ResponseEntity.ok(view);
    }


    // DTO simple pour retourner l'agence
    @Data
    static class AgenceView {
        private Long id;
        private String code;
        private String designation;
        private String adresse;
        private String ville;
        private String pays;
        private String region;
        private String telephoneFixe;
        private String fax;
        private String boitePostale;
        private Boolean active;
    }
    
    private AgenceView mapToView(Agence agence) {
        AgenceView view = new AgenceView();
        view.id=agence.getId();
        view.code=agence.getCode();
        view.designation=agence.getDesignation();
        view.adresse=agence.getAdresse();
        view.ville=agence.getArrondissement() != null? agence.getArrondissement().getName() : null;
        view.pays=agence.getPays() != null? agence.getPays().getNom() : null;
        view.region= agence.getRegion() != null? agence.getRegion().getName(): null;
        view.telephoneFixe=agence.getTelephoneFixe();
        view.fax=agence.getFax();
        view.boitePostale=agence.getBoitePostale();
        view.active=agence.getActive();
        return view;
    }


    
    
 
}
