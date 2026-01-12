package com.campost.dmp.client.service;


import com.campost.dmp.referentiel.entity.TypeClient;
import com.campost.dmp.referentiel.repository.TypeClientRepository;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TypeClientService {

    private final TypeClientRepository typeClientRepository;

    /**
     * Création d’un type de client
     */
    public TypeClient create(TypeClient payload) {

        if (typeClientRepository.existsByCode(payload.getCode())) {
            throw new IllegalArgumentException("Un type client avec ce code existe déjà");
        }

        payload.setId(null);
        return typeClientRepository.save(payload);
    }

    /**
     * Liste de tous les types de clients
     */
    public List<TypeClient> findAll() {
        return typeClientRepository.findAll();
    }

    /**
     * Détail par ID
     */
    public TypeClient findById(Long id) {
        return typeClientRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Type client introuvable"));
    }

    /**
     * Mise à jour
     */
    public TypeClient update(Long id, TypeClient payload) {

        TypeClient existing = typeClientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException(
                        "TypeClient introuvable avec l'id : " + id
                ));

        existing.setCode(payload.getCode());
        existing.setLibelle(payload.getLibelle());
        existing.setDescription(payload.getDescription());
        existing.setUpdateAt(LocalDateTime.now());


        return typeClientRepository.save(existing);
    }

    /**
     * Suppression
     */
    public void delete(Long id) {

        if (!typeClientRepository.existsById(id)) {
            throw new IllegalArgumentException("Type client introuvable");
        }

        typeClientRepository.deleteById(id);
    }
}
