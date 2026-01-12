package com.campost.dmp.facturation.service;



import org.springframework.stereotype.Service;

import com.campost.dmp.facturation.entity.ServiceSpecial;
import com.campost.dmp.facturation.repository.ServiceSpecialRepository;

import lombok.RequiredArgsConstructor;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class ServiceSpecialAgenceService {
    public static final String CODE_AR = "ACCUSE_RECEPTION";

    private final ServiceSpecialRepository repo;

    /*public ServiceSpecialAgenceService(ServiceSpecialAgenceRepository repo) {
        this.repo = repo;
    }*/
   /* public ServiceSpecial getAR(Long utilisateurId) {
        return repo.findByAgenceIdAndCode(utilisateurId, CODE_AR)
                .orElseGet(() -> ServiceSpecial.builder()
                        .utilisateurId(utilisateurId)
                        .code(CODE_AR)
                        .libelle("Accusé de réception")
                        .montantHt(BigDecimal.valueOf(2000))
                        .appliqueTva(true)
                        .actif(true)
                        .build());
    }*/

    /*public ServiceSpecialAgence getAR(Long agenceId) {
        return repo.findByAgenceIdAndCode(agenceId, CODE_AR)
                .orElseGet(() -> ServiceSpecialAgence.builder()
                        .agenceId(agenceId)
                        .code(CODE_AR)
                        .libelle("Accusé de réception")
                        .montantHt(BigDecimal.valueOf(2000))
                        .appliqueTva(true)
                        .actif(true)
                        .build());
    }*/
    
    
    
    public ServiceSpecial getAR(String code) {
        return repo.findByCode(code)
                .orElseThrow(() -> new ServiceSpecialNotFoundException(code));
    }
}
