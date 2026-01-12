package com.campost.dmp.facturation.interfaces;
import com.campost.dmp.facturation.entity.TypeEnvoie;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface TypeEnvoieService {

    TypeEnvoie create(TypeEnvoie typeEnvoie);

    TypeEnvoie update(Long id, TypeEnvoie typeEnvoie);

    Optional<TypeEnvoie> findById(Long id);

    Optional<TypeEnvoie> findByCode(String code);

    List<TypeEnvoie> findAll();

    void delete(Long id);
}
