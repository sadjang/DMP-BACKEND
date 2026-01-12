package com.campost.dmp.facturation.service;



import com.campost.dmp.facturation.entity.TypeEnvoie;
import com.campost.dmp.facturation.interfaces.TypeEnvoieService;
import com.campost.dmp.facturation.repository.TypeEnvoieRepository;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import jakarta.persistence.EntityNotFoundException;

@Service
@RequiredArgsConstructor
public class TypeEnvoieServiceImpl implements TypeEnvoieService {

    private final TypeEnvoieRepository typeEnvoieRepository;

    @Override
    public TypeEnvoie create(TypeEnvoie typeEnvoie) {

        if (typeEnvoieRepository.existsByCode(typeEnvoie.getCode())) {
            throw new IllegalArgumentException("Un TypeEnvoie avec ce code existe déjà");
        }

        if (typeEnvoieRepository.existsByNameIgnoreCase(typeEnvoie.getName())) {
            throw new IllegalArgumentException("Un TypeEnvoie avec ce nom existe déjà");
        }

        return typeEnvoieRepository.save(typeEnvoie);
    }

    @Override
    public TypeEnvoie update(Long id, TypeEnvoie typeEnvoie) {

        TypeEnvoie existing = typeEnvoieRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("TypeEnvoie introuvable avec l'id : " + id));

        existing.setName(typeEnvoie.getName());
        existing.setCode(typeEnvoie.getCode());
        existing.setDescription(typeEnvoie.getDescription());

        return typeEnvoieRepository.save(existing);
    }

    @Override
    public Optional<TypeEnvoie> findById(Long id) {
        return typeEnvoieRepository.findById(id);
    }

    @Override
    public Optional<TypeEnvoie> findByCode(String code) {
        return typeEnvoieRepository.findByCode(code);
    }

    @Override
    public List<TypeEnvoie> findAll() {
        return typeEnvoieRepository.findAll();
    }

    @Override
    public void delete(Long id) {

        if (!typeEnvoieRepository.existsById(id)) {
            throw new EntityNotFoundException("TypeEnvoie introuvable avec l'id : " + id);
        }

        typeEnvoieRepository.deleteById(id);
    }
}
