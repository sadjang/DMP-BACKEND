package com.campost.dmp.referentiel.service;
import com.campost.dmp.referentiel.entity.Pays;
import com.campost.dmp.referentiel.entity.Region;
import com.campost.dmp.referentiel.interfaces.RegionService;
import com.campost.dmp.referentiel.repository.PaysRepository;
import com.campost.dmp.referentiel.repository.RegionRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class RegionServiceImpl implements RegionService {

    private final RegionRepository regionRepository;
    private final PaysRepository paysRepository;

    /* =======================
       CRUD
       ======================= */

    @Override
    public Region create(Region region) {

        if (regionRepository.existsByName(region.getName())) {
            throw new IllegalArgumentException("Une région avec ce nom existe déjà");
        }

        // Sécuriser la relation Pays
        Long paysId = region.getPays().getId();
        Pays pays = paysRepository.findById(paysId)
                .orElseThrow(() -> new EntityNotFoundException("Pays introuvable"));

        region.setPays(pays);

        return regionRepository.save(region);
    }

    @Override
    public Region update(Long id, Region region) {

        Region existing = regionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Région introuvable"));

        existing.setName(region.getName());
        existing.setDescription(region.getDescription());

        if (region.getPays() != null && region.getPays().getId() != null) {
            Pays pays = paysRepository.findById(region.getPays().getId())
                    .orElseThrow(() -> new EntityNotFoundException("Pays introuvable"));
            existing.setPays(pays);
        }

        return regionRepository.save(existing);
    }

    @Override
    public void delete(Long id) {
        if (!regionRepository.existsById(id)) {
            throw new EntityNotFoundException("Région introuvable");
        }
        regionRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Region findById(Long id) {
        return regionRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Région introuvable"));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Region> findAll() {
        return regionRepository.findAll();
    }

    /* =======================
       Recherches métier
       ======================= */

    @Override
    @Transactional(readOnly = true)
    public Optional<Region> findByName(String name) {
        return regionRepository.findByName(name);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByName(String name) {
        return regionRepository.existsByName(name);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Region> findByPays(Long paysId) {
        return regionRepository.findByPaysId(paysId);
    }
}
