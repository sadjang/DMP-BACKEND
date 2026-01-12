package com.campost.dmp.facturation.service;


import com.campost.dmp.facturation.entity.ObjetAutorise;
import com.campost.dmp.facturation.interfaces.ObjetAutoriseService;
import com.campost.dmp.facturation.repository.ObjetAutoriseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class ObjetAutoriseServiceImpl implements ObjetAutoriseService {

    private final ObjetAutoriseRepository objetAutoriseRepository;

    /* =======================
       CRUD
       ======================= */

    @Override
    public ObjetAutorise create(ObjetAutorise objetAutorise) {
        if (objetAutoriseRepository.existsByName(objetAutorise.getName())) {
            throw new IllegalArgumentException(
                "Un objet autorisé avec ce nom existe déjà"
            );
        }
        return objetAutoriseRepository.save(objetAutorise);
    }

    @Override
    public ObjetAutorise update(Long id, ObjetAutorise objetAutorise) {
        ObjetAutorise existing = objetAutoriseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Objet autorisé introuvable avec l'id : " + id
                ));

        existing.setName(objetAutorise.getName());
        existing.setDescription(objetAutorise.getDescription());

        return objetAutoriseRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ObjetAutorise> findById(Long id) {
        return objetAutoriseRepository.findById(id);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ObjetAutorise> findAll() {
        return objetAutoriseRepository.findAll();
    }

    @Override
    public void delete(Long id) {
        if (!objetAutoriseRepository.existsById(id)) {
            throw new IllegalArgumentException(
                "Impossible de supprimer : objet autorisé introuvable"
            );
        }
        objetAutoriseRepository.deleteById(id);
    }

    /* =======================
       Méthodes métier
       ======================= */

    @Override
    @Transactional(readOnly = true)
    public Optional<ObjetAutorise> findByName(String name) {
        return objetAutoriseRepository.findByName(name);
    }

    @Override
    public boolean existsByName(String name) {
        return objetAutoriseRepository.existsByName(name);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ObjetAutorise> searchByName(String keyword) {
        return objetAutoriseRepository.search(keyword);
    }
}
