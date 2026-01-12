package com.campost.dmp.facturation.repository;

import com.campost.dmp.facturation.entity.BonPriseEnCharge;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BonPriseEnChargeRepository extends JpaRepository<BonPriseEnCharge, Long> {
    Optional<BonPriseEnCharge> findByReference(String reference);
}
