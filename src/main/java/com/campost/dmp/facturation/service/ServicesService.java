package com.campost.dmp.facturation.service;
import com.campost.dmp.facturation.entity.Services;
import com.campost.dmp.facturation.entity.TypeEnvoie;
import com.campost.dmp.facturation.repository.ServicesRepository;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ServicesService {

    private final ServicesRepository servicesRepository;

    /* =======================
       CRUD de base
       ======================= */

    public Services save(Services services) {

        if (servicesRepository.existsByName(services.getName())) {
            throw new IllegalArgumentException(
                "Un service avec le nom '" + services.getName() + "' existe déjà"
            );
        }

        if (servicesRepository.existsByCode(services.getCode())) {
            throw new IllegalArgumentException(
                "Un service avec le code '" + services.getCode() + "' existe déjà"
            );
        }

        return servicesRepository.save(services);
    }

    public Services update(Long id, Services services) {
        Services existing = findById(id);

        existing.setName(services.getName());
        existing.setCode(services.getCode());
        existing.setDescription(services.getDescription());
        existing.setTypeEnvoi(services.getTypeEnvoi());
        existing.setTarification(services.getTarification());

        return servicesRepository.save(existing);
    }

    public Services findById(Long id) {
        return servicesRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalArgumentException("Service introuvable avec l'id : " + id)
                );
    }

    public List<Services> findAll() {
        return servicesRepository.findAll();
    }

    public void delete(Long id) {
        if (!servicesRepository.existsById(id)) {
            throw new IllegalArgumentException(
                "Impossible de supprimer : service introuvable avec l'id " + id
            );
        }
        servicesRepository.deleteById(id);
    }

    /* =======================
       Recherches métier
       ======================= */

    public Optional<Services> findByName(String name) {
        return servicesRepository.findByName(name);
    }

    public Optional<Services> findByCode(String code) {
        return servicesRepository.findByCode(code);
    }

    public List<Services> findByTypeEnvoi(TypeEnvoie typeEnvoi) {
        return servicesRepository.findByTypeEnvoi(typeEnvoi);
    }

    public List<Services> findByTypeEnvoiId(Long typeEnvoiId) {
        return servicesRepository.findByTypeEnvoi_Id(typeEnvoiId);
    }

    public List<Services> findByTarificationId(Long tarificationId) {
        return servicesRepository.findByTarification_Id(tarificationId);
    }
}
