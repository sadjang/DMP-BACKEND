package com.campost.dmp.facturation.service;


import org.springframework.stereotype.Service;

import com.campost.dmp.client.repository.ClientRepository;
import com.campost.dmp.facturation.entity.ParametreSysteme;
import com.campost.dmp.facturation.repository.BonPriseEnChargeRepository;
import com.campost.dmp.facturation.repository.FactureRepository;
import com.campost.dmp.facturation.repository.ParametreSystemeRepository;
import com.campost.dmp.referentiel.repository.TarifContratRepository;
import com.campost.dmp.referentiel.repository.TauxRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ParametreSystemeService {
    private final ParametreSystemeRepository repo;
/*
    public ParametreSystemeService(ParametreSystemeRepository repo) {
        this.repo = repo;
    }
*/
    public String get(String key, String def) {
        return repo.findById(key).map(ParametreSysteme::getValue).orElse(def);
    }
}
