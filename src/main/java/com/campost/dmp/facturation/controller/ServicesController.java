package com.campost.dmp.facturation.controller;

import com.campost.dmp.enumeration.TypeEnvoi;
import com.campost.dmp.facturation.dto.ServicesDto;
import com.campost.dmp.facturation.entity.Services;
import com.campost.dmp.facturation.entity.TypeEnvoie;
import com.campost.dmp.facturation.repository.ServicesRepository;
import com.campost.dmp.facturation.repository.TypeEnvoieRepository;
import com.campost.dmp.referentiel.entity.Tarification;
import com.campost.dmp.referentiel.repository.TarificationRepository;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/services")
@RequiredArgsConstructor
public class ServicesController {

    private final ServicesRepository servicesRepository;
    private final TarificationRepository tarificationRepository;
    private final TypeEnvoieRepository typeEnvoieRepository;
    

    /**
     * Vérifie l'authentification
     */
    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null && authentication.isAuthenticated();
    }

    /**
     * 🔐 Création d’un service
     */
    
    @PostMapping("/create")
    public ResponseEntity<ServicesDto> create(
            @RequestBody ServicesDto payload,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Services service = new Services();
        service.setName(payload.name());
        service.setCode(payload.code());
        service.setDescription(payload.description());

        // 🔹 Assigner TypeEnvoie via code
        if (payload.typeEnvoiCode() != null && !payload.typeEnvoiCode().isBlank()) {
            TypeEnvoie te = typeEnvoieRepository.findByCode(payload.typeEnvoiCode())
                    .orElseThrow(() -> new RuntimeException("TypeEnvoie not found for code: " + payload.typeEnvoiCode()));
            service.setTypeEnvoi(te);
        }

        // 🔹 Assigner tarification
        if (payload.tarificationId() != null) {
            Tarification tarification = tarificationRepository.findById(payload.tarificationId())
                    .orElseThrow(() -> new RuntimeException("Tarification not found"));
            service.setTarification(tarification);
        }

        Services saved = servicesRepository.save(service);

        ServicesDto response = new ServicesDto(
                saved.getId(),
                saved.getName(),
                saved.getCode(),
                saved.getDescription(),
                saved.getTypeEnvoi() != null ? saved.getTypeEnvoi().getCode() : null,
                saved.getTarification() != null ? saved.getTarification().getId() : null
        );

        return ResponseEntity.ok(response);
    }

 
    

    /**
     * 🔐 Liste des services
     */
    @Transactional
    @GetMapping
    public ResponseEntity<List<Services>> findAll(
            @RequestParam(name = "typeEnvoiCode", required = false) String typeEnvoiCode,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        System.out.println("===== FIND ALL SERVICES =====");
        System.out.println("typeEnvoiCode = " + typeEnvoiCode);

        List<Services> services;

        if (typeEnvoiCode != null && !typeEnvoiCode.isBlank()) {
            TypeEnvoie te = typeEnvoieRepository.findByCode(typeEnvoiCode)
                    .orElse(null);

            if (te == null) {
                System.out.println("⚠️ TypeEnvoie introuvable pour le code : " + typeEnvoiCode);
                services = List.of();
            } else {
                System.out.println("✔ TypeEnvoie trouvé : id=" + te.getId() + ", code=" + te.getCode());
                services = servicesRepository.findByTypeEnvoi(te);
            }
        } else {
            System.out.println("✔ Aucun filtre TypeEnvoi → récupération de tous les services");
            services = servicesRepository.findAll();
        }

        System.out.println("Nombre de services trouvés = " + services.size());

        for (Services s : services) {
            System.out.println("--------------------------------------------------");
            System.out.println("Service ID       : " + s.getId());
            System.out.println("Service Name     : " + s.getName());
            System.out.println("Service Code     : " + s.getCode());
            System.out.println("Description      : " + s.getDescription());

            if (s.getTypeEnvoi() != null) {
                System.out.println("TypeEnvoi        : id=" + s.getTypeEnvoi().getId()
                        + ", code=" + s.getTypeEnvoi().getCode()
                        + ", libellé=" + s.getTypeEnvoi().getName());
            } else {
                System.out.println("TypeEnvoi        : null");
            }

            if (s.getTarification() != null) {
                System.out.println("Tarification     : id=" + s.getTarification().getId()
                        + ", code=" + s.getTarification().getId()
                        + ", libellé=" + s.getTarification().getName());
            } else {
                System.out.println("Tarification     : null");
            }
        }

        System.out.println("===== FIN FIND ALL SERVICES =====");

        return ResponseEntity.ok(services);
    }


    
    
    
    
    /**
     * 🔐 Liste des services
     */
    @Transactional
    @GetMapping("/typeEnvoiId")
    public ResponseEntity<List<Services>> findAllbytypEnvoiId(
            @RequestParam(name = "typeEnvoiId", required = false) Long typeEnvoiId,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        System.out.println("===== FIND ALL SERVICES form type id =====");
        System.out.println("typeEnvoiId = " + typeEnvoiId);

        List<Services> services;

        if (typeEnvoiId != null) {
            TypeEnvoie te = typeEnvoieRepository.findById(typeEnvoiId)
                    .orElse(null);

            if (te == null) {
                System.out.println("⚠️ TypeEnvoie introuvable pour le code : " + typeEnvoiId);
                services = List.of();
            } else {
                System.out.println("✔ TypeEnvoie trouvé : id=" + te.getId() + ", code=" + te.getCode());
                services = servicesRepository.findByTypeEnvoi(te);
            }
        } else {
            System.out.println("✔ Aucun filtre TypeEnvoi → récupération de tous les services");
            services = servicesRepository.findAll();
        }

        System.out.println("Nombre de services trouvés = " + services.size());

        for (Services s : services) {
            System.out.println("--------------------------------------------------");
            System.out.println("Service ID       : " + s.getId());
            System.out.println("Service Name     : " + s.getName());
            System.out.println("Service Code     : " + s.getCode());
            System.out.println("Description      : " + s.getDescription());

            if (s.getTypeEnvoi() != null) {
                System.out.println("TypeEnvoi        : id=" + s.getTypeEnvoi().getId()
                        + ", code=" + s.getTypeEnvoi().getCode()
                        + ", libellé=" + s.getTypeEnvoi().getName());
            } else {
                System.out.println("TypeEnvoi        : null");
            }

            if (s.getTarification() != null) {
                System.out.println("Tarification     : id=" + s.getTarification().getId()
                        + ", code=" + s.getTarification().getId()
                        + ", libellé=" + s.getTarification().getName());
            } else {
                System.out.println("Tarification     : null");
            }
        }

        System.out.println("===== FIN FIND ALL SERVICES =====");

        return ResponseEntity.ok(services);
    }


  
    
    
    

    /**
     * 🔐 Détail par ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<ServicesDto> findById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return servicesRepository.findById(id)
                .map(s -> new ServicesDto(
                        s.getId(),
                        s.getName(),
                        s.getCode(),
                        s.getDescription(),
                        s.getTypeEnvoi() != null ? s.getTypeEnvoi().getCode() : null, // <-- récupère le code
                        s.getTarification() != null ? s.getTarification().getId() : null
                ))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }


    /**
     * 🔐 Mise à jour
     */
    @PutMapping("/{id}")
    public ResponseEntity<ServicesDto> update(
            @PathVariable Long id,
            @RequestBody ServicesDto payload,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return servicesRepository.findById(id)
                .map(existing -> {
                    existing.setName(payload.name());
                    existing.setCode(payload.code());
                    existing.setDescription(payload.description());

                    // 🔹 Mettre à jour TypeEnvoie depuis le code
                    if (payload.typeEnvoiCode() != null && !payload.typeEnvoiCode().isBlank()) {
                        TypeEnvoie te = typeEnvoieRepository.findByCode(payload.typeEnvoiCode())
                                .orElseThrow(() -> new RuntimeException(
                                        "TypeEnvoie not found for code: " + payload.typeEnvoiCode()));
                        existing.setTypeEnvoi(te);
                    } else {
                        existing.setTypeEnvoi(null);
                    }

                    // 🔹 Mettre à jour tarification
                    if (payload.tarificationId() != null) {
                        Tarification tarification = tarificationRepository.findById(payload.tarificationId())
                                .orElseThrow(() -> new RuntimeException("Tarification not found"));
                        existing.setTarification(tarification);
                    } else {
                        existing.setTarification(null);
                    }

                    Services updated = servicesRepository.save(existing);

                    ServicesDto response = new ServicesDto(
                            updated.getId(),
                            updated.getName(),
                            updated.getCode(),
                            updated.getDescription(),
                            updated.getTypeEnvoi() != null ? updated.getTypeEnvoi().getCode() : null,
                            updated.getTarification() != null ? updated.getTarification().getId() : null
                    );

                    return ResponseEntity.ok(response);
                })
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    /**
     * 🔐 Suppression
     */
  /*  @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(
            @PathVariable Long id,
            Authentication authentication
    ) {
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        if (!servicesRepository.existsById(id)) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Service introuvable");
        }

        servicesRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }*/
    
    @PostMapping("/{id}")
    public ResponseEntity<?> toggleStatus(
            @PathVariable Long id,
            Authentication authentication
    ) {
        // Vérification authentification
        if (!isAuthenticated(authentication)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        // Récupération du service
        return servicesRepository.findById(id).map(service -> {
            // Inverse le statut
            service.setStatus(!service.isStatus());
            // Mise à jour de la date
            service.setUpdateAt(LocalDateTime.now());
            // Sauvegarde
            servicesRepository.save(service);

            String message = service.isStatus() 
                    ? "Service activé avec succès" 
                    : "Service désactivé avec succès";

            return ResponseEntity.ok().body(message);
        }).orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Service introuvable"));
    }

}