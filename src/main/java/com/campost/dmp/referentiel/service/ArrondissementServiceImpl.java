package com.campost.dmp.referentiel.service;

import com.campost.dmp.referentiel.entity.Arrondissement;
import com.campost.dmp.referentiel.entity.Region;
import com.campost.dmp.referentiel.interfaces.ArrondissementService;
import com.campost.dmp.referentiel.repository.ArrondissementRepository;
import com.campost.dmp.referentiel.repository.RegionRepository;


import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ArrondissementServiceImpl implements ArrondissementService {

    private final ArrondissementRepository arrondissementRepository;
    private final RegionRepository regionRepository;

    /* =======================
       CRUD
       ======================= */

    @Override
    public Arrondissement create(Arrondissement arrondissement) {

        if (arrondissement.getRegion() == null ||
            arrondissement.getRegion().getId() == null) {
            throw new IllegalArgumentException("La région est obligatoire");
        }

        // Vérifier doublon (nom + région)
        arrondissementRepository
                .findByNameAndRegion(
                        arrondissement.getName(),
                        arrondissement.getRegion()
                )
                .ifPresent(a -> {
                    throw new IllegalStateException(
                            "Arrondissement déjà existant pour cette région"
                    );
                });

        return arrondissementRepository.save(arrondissement);
    }

    @Override
    public Arrondissement update(Long id, Arrondissement data) {

        Arrondissement existing = arrondissementRepository.findById(id)
                .orElseThrow(() ->
                        new IllegalStateException("Arrondissement introuvable : " + id)
                );

        existing.setName(data.getName());
        existing.setDescription(data.getDescription());

        if (data.getRegion() != null) {
            Region region = regionRepository.findById(data.getRegion().getId())
                    .orElseThrow(() ->
                            new IllegalStateException("Région introuvable")
                    );
            existing.setRegion(region);
        }

        return arrondissementRepository.save(existing);
    }

    @Override
    public void delete(Long id) {
        if (!arrondissementRepository.existsById(id)) {
            throw new IllegalStateException("Arrondissement introuvable : " + id);
        }
        arrondissementRepository.deleteById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Arrondissement> findById(Long id) {
        return arrondissementRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Arrondissement> findAll() {
        return arrondissementRepository.findAll();
    }

    /* =======================
       Métier
       ======================= */

    @Override
    @Transactional(readOnly = true)
    public List<Arrondissement> findByRegionId(Long regionId) {
        return arrondissementRepository.findByRegion_Id(regionId);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Arrondissement> findByNameAndRegion(
            String name,
            Long regionId
    ) {
        Region region = regionRepository.findById(regionId)
                .orElseThrow(() ->
                        new IllegalStateException("Région introuvable")
                );

        return arrondissementRepository.findByNameAndRegion(name, region);
    }
    
    
   

	@Override
	public List<Arrondissement> getByPays(Long paysId) {
		// TODO Auto-generated method stub
		 return arrondissementRepository.findByPaysId(paysId);
	}
}
