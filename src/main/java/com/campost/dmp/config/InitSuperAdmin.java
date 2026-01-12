package com.campost.dmp.config;

import com.campost.dmp.referentiel.entity.Groupe;
import com.campost.dmp.administrateur.entity.Utilisateur;
import com.campost.dmp.referentiel.repository.GroupeRepository;
import com.campost.dmp.referentiel.repository.UtilisateurRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

@Configuration
public class InitSuperAdmin implements ApplicationRunner {
    private static final Logger log = LoggerFactory.getLogger(InitSuperAdmin.class);

    private final UtilisateurRepository userRepo;
    private final GroupeRepository groupeRepo;

    public InitSuperAdmin(UtilisateurRepository userRepo, GroupeRepository groupeRepo) {
        this.userRepo = userRepo;
        this.groupeRepo = groupeRepo;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        try {
            // 1) Créer/activer le groupe ADMIN
            Groupe adminGroup = groupeRepo.findByCode("ADMIN").orElseGet(() -> {
                Groupe g = new Groupe();
                g.setCode("ADMIN");
                g.setLibelle("Administrateurs");
                g.setActive(Boolean.TRUE);
                return groupeRepo.save(g);
            });
            if (adminGroup.getActive() == null || !adminGroup.getActive()) {
                adminGroup.setActive(Boolean.TRUE);
                adminGroup = groupeRepo.save(adminGroup);
            }

            // 2) Créer l'utilisateur super admin s'il n'existe pas
            Optional<Utilisateur> existing = userRepo.findByLogin("admin");
            if (existing.isEmpty()) {
                Utilisateur u = new Utilisateur();
                u.setLogin("admin");
                u.setNom("Super");
                u.setPrenom("Admin");
                u.setActive(Boolean.TRUE);
                u.setMustChangePassword(Boolean.TRUE);
                String hash = new BCryptPasswordEncoder().encode("admin123");
                u.setPasswordHash(hash);
                Set<Groupe> gs = new HashSet<>();
                gs.add(adminGroup);
                u.setGroupes(gs);
                userRepo.save(u);
                log.info("Super admin initialisé: login=admin, mot de passe=admin123 (à changer au 1er login)");
            } else {
                // s'assurer qu'il est actif et dans le groupe ADMIN
                Utilisateur u = existing.get();
                // recharger avec groupes pour éviter LazyInitializationException
                u = userRepo.findWithGroupesById(u.getId()).orElse(u); 
                boolean changed = false;
                if (Boolean.FALSE.equals(u.getActive())) { u.setActive(Boolean.TRUE); changed = true; }
                if (u.getGroupes() == null || u.getGroupes().stream().noneMatch(g -> "ADMIN".equalsIgnoreCase(g.getCode()))) {
                    Set<Groupe> gs = (u.getGroupes() == null) ? new HashSet<>() : new HashSet<>(u.getGroupes());
                    gs.add(adminGroup);
                    u.setGroupes(gs);
                    changed = true;
                }
                if (changed) userRepo.save(u); 
            }
        } catch (Exception e) {
            log.warn("InitSuperAdmin: échec initialisation: {}: {}", e.getClass().getSimpleName(), e.getMessage());
        }
    }
}
