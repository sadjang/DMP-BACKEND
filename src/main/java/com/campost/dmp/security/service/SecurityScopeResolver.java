package com.campost.dmp.security.service;



import com.campost.dmp.administrateur.entity.Utilisateur;

import com.campost.dmp.referentiel.entity.Agence;
import com.campost.dmp.referentiel.entity.Region;
import com.campost.dmp.referentiel.repository.AgenceRepository;
import com.campost.dmp.referentiel.repository.RegionRepository;
import com.campost.dmp.security.entity.UserScopeContext;

import java.util.ArrayList;
import java.util.List;

public final class SecurityScopeResolver {

    private SecurityScopeResolver() {}

    public static UserScopeContext resolve(
            Object principal,
            AgenceRepository agenceRepo,
            RegionRepository regionRepo
    ) {
        // 1. Cast sécurisé
        if (!(principal instanceof Utilisateur user)) {
            throw new IllegalStateException("Utilisateur non authentifié");
        }

        List<Long> agenceIdsRegion = null;
        Long createdBy = null;
        Long agenceId = null;
        Long clientId = null;

        // 2. Cas CLIENT
        if (user.getClientId() != null) {
            clientId = user.getClientId();
        }
        // 3. Cas EMPLOYÉ
        else {
            Scope scope = UserContext.resolveScope(user);

            if (scope == Scope.USER) {
                createdBy = user.getId();

            } else if (scope == Scope.AGENCE && user.getAgence() != null) {
                agenceId = user.getAgence().getId();

            } else if (
                scope == Scope.REGION &&
                user.getAgence() != null &&
                user.getAgence().getRegion() != null
            ) {
                String str_region = user.getAgence().getRegion().getName();
                Region region = regionRepo.findByName(str_region)
                        .orElseThrow(() ->
                                new IllegalStateException("Région introuvable : " + str_region)
                        );
                List<Agence> agences = agenceRepo.findByRegion(region);
                agenceIdsRegion = new ArrayList<>();

                for (Agence a : agences) {
                    if (a.getId() != null) {
                        agenceIdsRegion.add(a.getId());
                    }
                }
            }
        }

        // 4. Retour du contexte
        return UserScopeContext.builder()
                .userId(user.getId())
                .clientId(clientId)
                .agenceId(agenceId)
                .agenceIdsRegion(agenceIdsRegion)
                .createdBy(createdBy)
                .build();
    }
}
