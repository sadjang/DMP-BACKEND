package com.campost.dmp.facturation.controller;



import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.config.SecurityUtils;
import com.campost.dmp.facturation.entity.ServiceSpecial;
import com.campost.dmp.facturation.repository.ColisRepository;
import com.campost.dmp.facturation.repository.EnvoiRepository;
import com.campost.dmp.facturation.repository.ServiceSpecialRepository;
import com.campost.dmp.facturation.repository.ServicesRepository;
import com.campost.dmp.facturation.repository.TypeEnvoieRepository;
import com.campost.dmp.facturation.service.ParametreSystemeService;
import com.campost.dmp.facturation.service.PdfReceiptService;
import com.campost.dmp.facturation.service.ServiceSpecialAgenceService;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.TarificationRepository;
import com.campost.dmp.referentiel.repository.ZoneRepository;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;
import java.util.List;


@RestController
@RequestMapping("/api/services-speciaux")
@RequiredArgsConstructor
public class ServiceSpecialController {

    private final ServiceSpecialRepository repo;
    /**
     * Créer un service spécial
     */
    @PostMapping
    public ResponseEntity<ServiceSpecial> create(
            @RequestBody ServiceSpecial service,
            Authentication authentication
    ) {
        // 1️⃣ Récupération sécurisée de l'utilisateur connecté
        Utilisateur user = SecurityUtils.currentUser(authentication);

        // 2️⃣ Forcer l’utilisateur propriétaire du service
        service.setUtilisateurId(user.getId());

        // 3️⃣ Sécurité : on empêche toute tentative de forçage côté client
        service.setId(null);

        // 4️⃣ Sauvegarde
        ServiceSpecial saved = repo.save(service);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(saved);
    }


    /**
     * Lister tous les services spéciaux
     */
    @GetMapping
    public ResponseEntity<List<ServiceSpecial>> findAll() {
        return ResponseEntity.ok(repo.findAll());
    }

    /**
     * Récupérer un service spécial par ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ServiceSpecial> findById(@PathVariable Long id) {
        return repo.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Récupérer un service spécial par utilisateur et code
     */
    @GetMapping("/utilisateur/{utilisateurId}/code/{code}")
    public ResponseEntity<ServiceSpecial> findByUtilisateurAndCode(
            @PathVariable Long utilisateurId,
            @PathVariable String code
    ) {
        return repo.findByUtilisateurIdAndCode(utilisateurId, code)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<ServiceSpecial> update(
            @PathVariable Long id,
            @RequestBody ServiceSpecial updated,
            Authentication authentication
    ) {
    	 Utilisateur user = SecurityUtils.currentUser(authentication);
        return repo.findById(id)
                .map(existing -> {
                    existing.setUtilisateurId(user.getId());
                    existing.setCode(updated.getCode());
                    existing.setLibelle(updated.getLibelle());
                    existing.setMontantHt(updated.getMontantHt());
                   // existing.setAppliqueTva(updated.isAppliqueTva());
                    existing.setActif(updated.isActif());

                    ServiceSpecial saved = repo.save(existing);
                    return saved;
                })
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
    /**
     * Activer / Désactiver un service spécial
     */
    @PatchMapping("/{id}")
    public ResponseEntity<ServiceSpecial> changeActivation(
            @PathVariable Long id,
            @RequestParam("actif") boolean actif,
            Authentication authentication
    ) {
        Utilisateur user = SecurityUtils.currentUser(authentication);

        return repo.findById(id)
                .filter(s -> s.getUtilisateurId().equals(user.getId()))
                .map(service -> {
                    service.setActif(actif);
                    return ResponseEntity.ok(repo.save(service));
                })
                .orElse(ResponseEntity.status(HttpStatus.FORBIDDEN).build());
    }



    /**
     * Supprimer un service spécial
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        if (!repo.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        repo.deleteById(id);
        return ResponseEntity.noContent().build();
    }
    
    
    private ArDto toDto(ServiceSpecial s) {
        ArDto d = new ArDto(); 
       // d.agenceId = s.getUtilisateurId();
        //  avoir apris car le service special a été disossier de  de l'agence 
        d.montantHt = s.getMontantHt();
     ///   d.appliqueTva = s.isAppliqueTva();
        d.actif = s.isActif();
        return d; 
    }

    public static class ArDto {
        public BigDecimal montantHt;
        public Boolean appliqueTva;
        public Boolean actif;
    } 
    
    
}
